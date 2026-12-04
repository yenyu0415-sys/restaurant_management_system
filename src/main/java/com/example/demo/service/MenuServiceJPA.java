
package com.example.demo.service;

import com.example.demo.entity.Menu;
import com.example.demo.exception.InvalidMenuStateException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.MenuRepositoryJPA;
import com.example.demo.repository.OrderItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MenuServiceJPA {

    private final MenuRepositoryJPA menuRepositoryJPA;
    private final OrderItemRepository orderItemRepository;

    public MenuServiceJPA(
            MenuRepositoryJPA menuRepositoryJPA,
            OrderItemRepository orderItemRepository
    ) {
        this.menuRepositoryJPA = menuRepositoryJPA;
        this.orderItemRepository = orderItemRepository;
    }

    // 新增餐點
    public Menu saveMenu(Menu menu) {
        return menuRepositoryJPA.save(menu);
    }

    // 查詢販售中的餐點
    public List<Menu> getActiveMenus() {
        return menuRepositoryJPA.findByIsActiveTrue();
    }

    // 查詢所有餐點
    public List<Menu> getAllMenus() {
        return menuRepositoryJPA.findAll();
    }

    // 根據 ID 查詢餐點
    public Menu getById(Long id) {
        return menuRepositoryJPA.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Menu not found: " + id)
                );
    }

    // 編輯餐點名稱、價格及分類
    public Menu updateMenu(
            Long id,
            String name,
            int price,
            String category
    ) {
        Menu menu = getById(id);

        menu.setMenuName(name);
        menu.setPrice(price);
        menu.setCategory(category);

        return menuRepositoryJPA.save(menu);
    }

    // 停售餐點（保留資料及歷史訂單）
    public void deleteMenu(Long id) {
        Menu menu = getById(id);

        if (!menu.isActive()) {
            throw new InvalidMenuStateException(
                    "Menu is already inactive: " + id
            );
        }

        menu.setActive(false);
        menuRepositoryJPA.save(menu);
    }

    // 恢復販售餐點
    public Menu activateMenu(Long id) {
        Menu menu = getById(id);

        if (menu.isActive()) {
            throw new InvalidMenuStateException(
                    "Menu is already active: " + id
            );
        }

        menu.setActive(true);

        return menuRepositoryJPA.save(menu);
    }

    // 永久刪除餐點（僅限沒有任何訂單紀錄的餐點）
    @Transactional
    public void permanentlyDeleteMenu(Long id) {
        Menu menu = getById(id);

        boolean hasOrderHistory =
                orderItemRepository.existsByMenu_Id(id);

        if (hasOrderHistory) {
            throw new InvalidMenuStateException(
                    "Cannot permanently delete menu because order history exists: "
                            + id
            );
        }

        menuRepositoryJPA.delete(menu);
    }
}
