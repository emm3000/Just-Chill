package com.emm.justchill.core.database

internal val SEED_DEFAULT_ACCOUNT: String =
    """
    INSERT INTO accounts (accountId, name, type, currency, updatedAt, createdAt) VALUES
    ('ec1cf1d3-48e3-4237-9aa0-1dd9be3e6da3', 'Efectivo', 'Cash', 'PEN', 1736800000000, 1736800000000);
    """.trimIndent()
