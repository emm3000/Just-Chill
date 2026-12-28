package com.emm.justchill.core.database

internal val SEED_DEFAULT_CATEGORIES: String =
    """
    INSERT INTO categories (categoryId, name, icon, color, categoryType, isDefault, updatedAt, createdAt) VALUES
    ('9d2a0c6e-9d3b-4a2e-9d71-1a3e8d5a6b02', 'Comida', 'food', 'orange', 'Spend', 1, 1736800000000, 1736800000000),
    ('a1b2c3d4-5f6a-4e9a-b1c2-3d4e5f6a7b06', 'Transporte', 'car', 'blue', 'Spend', 1, 1736800000001, 1736800000001),
    ('c3c1d0a2-8f12-4b9e-9a36-1c4d2f0b2f01', 'Mercado', 'groceries', 'green', 'Spend', 1, 1736800000002, 1736800000002),
    ('f31e1909-e932-43a7-a2fc-e0557451aac5', 'Salidas', 'party', 'pink', 'Spend', 1, 1736800000003, 1736800000003),
    ('09c7773a-a191-42b2-9417-a9b995ab6f3d', 'Casa', 'home', 'purple', 'Spend', 1, 1736800000004, 1736800000004),
    ('10b3cefe-2596-4d83-b7d3-78d0a635c23a', 'Salud', 'hospital', 'red', 'Spend', 1, 1736800000005, 1736800000005),
    ('a7b8c9d1-2e3f-4b4c-f5a6-b7c8d9e10c', 'Servicios', 'utilities', 'yellow', 'Spend', 1, 1736800000006, 1736800000006),
    ('1ba72ee1-415e-4a08-bae4-a14a007a0da8', 'Ropa', 'clothes', 'teal', 'Spend', 1, 1736800000007, 1736800000007),
    ('75cb7353-7497-4654-a4d0-f1aa9f6cf791', 'Estudios', 'education', 'brown', 'Spend', 1, 1736800000008, 1736800000008),
    ('af82f121-30f3-4331-bb7f-c726f2a4af3c', 'Regalos', 'gift', 'pink', 'Spend', 1, 1736800000009, 1736800000009),
    ('22055941-7de6-43f4-97ed-0d0bcb305b39', 'Otros', 'wallet', 'gray', 'Spend', 1, 1736800000010, 1736800000010),
    ('e2f3a4b5-6c7d-4f8a-d9e1-f2a3b4c501', 'Sueldo', 'salary', 'green', 'Income', 1, 1736800000011, 1736800000011),
    ('08aa808c-0165-4bdc-a15d-8b49a073dee0', 'Ventas', 'shopping', 'blue', 'Income', 1, 1736800000012, 1736800000012),
    ('b9625963-dbb7-4c76-8393-e0bd15f12b3c', 'Propinas', 'tips', 'yellow', 'Income', 1, 1736800000013, 1736800000013),
    ('ee8698c7-5c11-419d-a6bb-0242e931c6b0', 'Otros', 'wallet', 'gray', 'Income', 1, 1736800000014, 1736800000014);
    """.trimIndent()
