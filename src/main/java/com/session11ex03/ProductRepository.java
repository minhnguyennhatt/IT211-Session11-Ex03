package com.session11ex03;

import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(String productId);
}