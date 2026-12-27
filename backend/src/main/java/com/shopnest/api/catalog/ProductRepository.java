package com.shopnest.api.catalog;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    Optional<Product> findBySlugAndActiveTrueAndCategoryActiveTrue(String slug);
    List<Product> findTop8ByFeaturedTrueAndActiveTrueAndCategoryActiveTrueOrderByRatingDesc();
    List<Product> findTop8ByBestSellerTrueAndActiveTrueAndCategoryActiveTrueOrderByReviewCountDesc();
    boolean existsBySlug(String slug);
}
