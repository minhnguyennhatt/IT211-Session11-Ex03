package com.session11ex03;

import java.util.Optional;

public interface CartRepository {
    Optional<ShoppingCart> findByUserId(String userId);

    ShoppingCart save(ShoppingCart cart);
}
