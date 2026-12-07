package com.example.demo;

import com.example.demo.entity.Employee;
import com.example.demo.repository.EmployeeRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    private static final String RAW_PASSWORD = "Test-password-123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void successfulEmployeeLoginGrantsAccessToProtectedEndpoint() throws Exception {
        Employee employee = createEmployee(true);
        CsrfData csrf = fetchCsrf(null);

        MvcResult login = submitLogin(employee, RAW_PASSWORD, csrf);

        assertEquals("/index.html", login.getResponse().getRedirectedUrl());
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session, "Successful login should create an authenticated session");

        mockMvc.perform(get("/employees/me").session(session))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.employeeId").value(employee.getEmployeeId()));
    }

    @Test
    void incorrectPasswordIsRejected() throws Exception {
        Employee employee = createEmployee(true);
        MvcResult login = submitLogin(employee, "incorrect-password", fetchCsrf(null));

        assertEquals("/login.html?error=true", login.getResponse().getRedirectedUrl());
        MvcResult protectedRequest = mockMvc.perform(get("/employees/me"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertTrue(protectedRequest.getResponse().getRedirectedUrl().endsWith("/login.html"));
    }

    @Test
    void inactiveEmployeeLoginIsRejected() throws Exception {
        Employee employee = createEmployee(false);
        MvcResult login = submitLogin(employee, RAW_PASSWORD, fetchCsrf(null));

        assertEquals("/login.html?error=true", login.getResponse().getRedirectedUrl());
        MvcResult protectedRequest = mockMvc.perform(get("/employees/me"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertTrue(protectedRequest.getResponse().getRedirectedUrl().endsWith("/login.html"));
    }

    @Test
    void unauthenticatedRequestToProtectedEndpointRedirectsToLogin() throws Exception {
        MvcResult result = mockMvc.perform(get("/employees/me"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        assertTrue(result.getResponse().getRedirectedUrl().endsWith("/login.html"));
    }

    @Test
    void csrfIsRequiredForAuthenticatedStateChangingRequest() throws Exception {
        Employee employee = createEmployee(true);
        MvcResult login = submitLogin(employee, RAW_PASSWORD, fetchCsrf(null));
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);

        CsrfData csrf = fetchCsrf(session);
        mockMvc.perform(post("/orders")
                        .session(session)
                        .contentType(APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/orders")
                        .session(session)
                        .cookie(csrf.cookie())
                        .header("X-XSRF-TOKEN", csrf.token())
                        .contentType(APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void logoutInvalidatesSessionAndRemovesProtectedAccess() throws Exception {
        Employee employee = createEmployee(true);
        MvcResult login = submitLogin(employee, RAW_PASSWORD, fetchCsrf(null));
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertNotNull(session);

        CsrfData csrf = fetchCsrf(session);
        mockMvc.perform(post("/logout")
                        .session(session)
                        .cookie(csrf.cookie())
                        .param("_csrf", csrf.token()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login.html?logout=true"));

        assertTrue(session.isInvalid(), "Logout should invalidate the HTTP session");
    }

    private Employee createEmployee(boolean active) {
        Employee employee = new Employee();
        employee.setEmployeeName("Security Test Employee");
        employee.setUsername("security-test-" + UUID.randomUUID());
        employee.setPassword(passwordEncoder.encode(RAW_PASSWORD));
        employee.setRole("STAFF");
        employee.setActive(active);
        return employeeRepository.saveAndFlush(employee);
    }

    private MvcResult submitLogin(Employee employee, String password, CsrfData csrf)
            throws Exception {
        return mockMvc.perform(post("/login")
                        .cookie(csrf.cookie())
                        .param("_csrf", csrf.token())
                        .param("employeeId", employee.getEmployeeId().toString())
                        .param("password", password))
                .andReturn();
    }

    private CsrfData fetchCsrf(MockHttpSession session) throws Exception {
        var request = get("/csrf");
        if (session != null) {
            request.session(session);
        }

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn();
        Matcher tokenMatcher = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(result.getResponse().getContentAsString());
        Cookie cookie = result.getResponse().getCookie("XSRF-TOKEN");

        assertTrue(tokenMatcher.find(), "The CSRF endpoint should return a token");
        assertNotNull(cookie, "The CSRF endpoint should issue its repository cookie");
        return new CsrfData(tokenMatcher.group(1), cookie);
    }

    private record CsrfData(String token, Cookie cookie) {
    }
}
