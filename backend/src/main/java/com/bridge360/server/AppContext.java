package com.bridge360.server;

import jakarta.persistence.EntityManagerFactory;

public record AppContext(EntityManagerFactory entityManagerFactory) {
}
