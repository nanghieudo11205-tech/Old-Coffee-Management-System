package com.qlcafe.backend.service;

import com.qlcafe.backend.entity.Category;
import com.qlcafe.backend.entity.Product;
import com.qlcafe.backend.repository.CategoryRepository;
import com.qlcafe.backend.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private ProductService productService;

    @Test
    void getAllProducts_withoutSearch_shouldReturnAvailableProducts() {
        Page<Product> expected = new PageImpl<>(List.of(new Product(1, "Bạc Xỉu", 30000.0, null, null, true)));
        when(productRepository.findByIsAvailableTrue(PageRequest.of(0, 10))).thenReturn(expected);

        Page<Product> result = productService.getAllProducts(0, 10, null);

        assertEquals(1, result.getTotalElements());
        verify(productRepository).findByIsAvailableTrue(PageRequest.of(0, 10));
    }

    @Test
    void getAllProducts_withSearch_shouldFilterByNameAndAvailability() {
        Page<Product> expected = new PageImpl<>(List.of(new Product(2, "Trà Đào", 45000.0, null, null, true)));
        when(productRepository.findByNameContainingIgnoreCaseAndIsAvailableTrue("trà", PageRequest.of(0, 10)))
                .thenReturn(expected);

        Page<Product> result = productService.getAllProducts(0, 10, "trà");

        assertEquals(1, result.getTotalElements());
        verify(productRepository).findByNameContainingIgnoreCaseAndIsAvailableTrue("trà", PageRequest.of(0, 10));
    }

    @Test
    void saveProduct_withoutFile_shouldSaveProductWithoutUploading() {
        Category category = new Category(1, "Cà phê pha máy", "Espresso");
        when(categoryRepository.findById(1)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product saved = productService.saveProduct("Americano", 35000.0, 1, null);

        assertEquals("Americano", saved.getName());
        assertEquals(35000.0, saved.getPrice());
        assertEquals(category, saved.getCategory());
        assertNull(saved.getImageUrl());
        verify(fileStorageService, never()).storeFile(any());
    }

    @Test
    void saveProduct_withFile_shouldStoreImageAndSetImageUrl() {
        Category category = new Category(2, "Trà trái cây", "Trà tươi");
        MockMultipartFile file = new MockMultipartFile("file", "tea.png", "image/png", new byte[]{1, 2, 3});

        when(categoryRepository.findById(2)).thenReturn(Optional.of(category));
        when(fileStorageService.storeFile(file)).thenReturn("https://res.cloudinary.com/demo/image/upload/tea.png");
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product saved = productService.saveProduct("Trà Vải", 45000.0, 2, file);

        assertEquals("https://res.cloudinary.com/demo/image/upload/tea.png", saved.getImageUrl());
        verify(fileStorageService).storeFile(file);
    }

    @Test
    void deleteProduct_shouldSoftDeleteBySettingIsAvailableFalse() {
        Product product = new Product(1, "Cà phê Đen", 25000.0, null, null, true);
        when(productRepository.findById(1)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        productService.deleteProduct(1);

        assertFalse(product.getIsAvailable());
        verify(productRepository).save(product);
        verify(productRepository, never()).delete(any());
        verify(productRepository, never()).deleteById(any());
    }
}
