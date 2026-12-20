package com.hyperion.service;

import com.hyperion.dataAccess.dao.CategoryDataAccess;
import com.hyperion.dataAccess.dao.ProductDataAccess;
import com.hyperion.model.Category;
import com.hyperion.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogueServiceImplTest {

    private ProductDataAccess productDataAccess;
    private CategoryDataAccess categoryDataAccess;
    private CatalogueServiceImpl catalogueService;

    @BeforeEach
    void setUp() {
        productDataAccess = mock(ProductDataAccess.class);
        categoryDataAccess = mock(CategoryDataAccess.class);
        catalogueService = new CatalogueServiceImpl(productDataAccess, categoryDataAccess);
    }

    // Tests de recherche, de filtrage et de tri des produits

    @Test
    void shouldFindAllProductsWhenNoCategoryAndNoSearch() {
        Product product = new Product();
        when(productDataAccess.findAll("nameAsc")).thenReturn(List.of(product));

        List<Product> products = catalogueService.findProducts(null);

        assertThat(products).containsExactly(product);
        verify(productDataAccess).findAll("nameAsc");
    }

    @Test
    void shouldFindProductsByCategory() {
        Product product = new Product();
        when(productDataAccess.findByCategory(1L, "nameAsc")).thenReturn(List.of(product));

        List<Product> products = catalogueService.findProducts(1L);

        assertThat(products).containsExactly(product);
        verify(productDataAccess).findByCategory(1L, "nameAsc");
    }

    @Test
    void shouldSearchByTrimmedNameWhenNoCategory() {
        Product product = new Product();
        when(productDataAccess.searchByName("m4", "priceAsc")).thenReturn(List.of(product));

        List<Product> products = catalogueService.findProducts(null, "  m4  ", "priceAsc");

        assertThat(products).containsExactly(product);
        verify(productDataAccess).searchByName("m4", "priceAsc");
    }

    @Test
    void shouldSearchByNameInsideCategory() {
        Product product = new Product();
        when(productDataAccess.searchByNameInCategory(2L, "m4", "nameDesc")).thenReturn(List.of(product));

        List<Product> products = catalogueService.findProducts(2L, "m4", "nameDesc");

        assertThat(products).containsExactly(product);
        verify(productDataAccess).searchByNameInCategory(2L, "m4", "nameDesc");
    }

    // Tests de récupération des catégories et des produits

    @Test
    void shouldFindAllCategories() {
        Category category = new Category();
        when(categoryDataAccess.findAllOrderByName()).thenReturn(List.of(category));

        List<Category> categories = catalogueService.findAllCategories();

        assertThat(categories).containsExactly(category);
    }

    @Test
    void shouldFindProductById() {
        Product product = new Product();
        when(productDataAccess.findById(1L)).thenReturn(Optional.of(product));

        Optional<Product> result = catalogueService.findProductById(1L);

        assertThat(result).contains(product);
    }

    // Tests de sauvegarde et de suppression des produits

    @Test
    void shouldSaveProduct() {
        Product product = new Product();
        when(productDataAccess.save(product)).thenReturn(product);

        Product saved = catalogueService.saveProduct(product);

        assertThat(saved).isSameAs(product);
        verify(productDataAccess).save(product);
    }

    @Test
    void shouldDeleteProductById() {
        Product product = new Product();
        product.setId(5L);

        catalogueService.deleteProduct(product);

        verify(productDataAccess).deleteById(5L);
    }

    // Test de recherche sans terme renseigné

    @Test
    void shouldHandleNullSearch() {
        Product product = new Product();

        when(productDataAccess.findAll("nameAsc"))
                .thenReturn(List.of(product));

        assertThat(catalogueService.findProducts(null, null, "nameAsc"))
                .containsExactly(product);

        verify(productDataAccess).findAll("nameAsc");
    }

    // Tests de recherche des produits par référence

    @Test
    void shouldFindProductByReference() {
        Product product = new Product();

        when(productDataAccess.findByReference("REF-001"))
                .thenReturn(Optional.of(product));

        assertThat(catalogueService.findProductByReference("REF-001"))
                .contains(product);
    }

    @Test
    void shouldReturnEmptyForUnknownReference() {
        when(productDataAccess.findByReference("UNKNOWN"))
                .thenReturn(Optional.empty());

        assertThat(catalogueService.findProductByReference("UNKNOWN"))
                .isEmpty();
    }

    // Tests de recherche des catégories par identifiant et par nom

    @Test
    void shouldFindCategoryById() {
        Category category = new Category();

        when(categoryDataAccess.findById(1L))
                .thenReturn(Optional.of(category));

        assertThat(catalogueService.findCategoryById(1L))
                .contains(category);
    }

    @Test
    void shouldReturnEmptyForUnknownCategoryId() {
        when(categoryDataAccess.findById(99L))
                .thenReturn(Optional.empty());

        assertThat(catalogueService.findCategoryById(99L))
                .isEmpty();
    }

    @Test
    void shouldFindCategoryByName() {
        Category category = new Category();

        when(categoryDataAccess.findByName("Accessories"))
                .thenReturn(Optional.of(category));

        assertThat(catalogueService.findCategoryByName("Accessories"))
                .contains(category);
    }

    @Test
    void shouldReturnEmptyForUnknownCategoryName() {
        when(categoryDataAccess.findByName("Unknown"))
                .thenReturn(Optional.empty());

        assertThat(catalogueService.findCategoryByName("Unknown"))
                .isEmpty();
    }
}