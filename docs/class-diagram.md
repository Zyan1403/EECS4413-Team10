# Class diagram

The backend follows **MVC with a DAO layer**. Each layer only calls the one below it, and `LayeredArchitectureTest` fails the build if a class breaks that rule.

To export a diagram as an image for the report, paste its code block into [mermaid.live](https://mermaid.live).

## 1. Backend layers

```mermaid
classDiagram
    direction TB

    class AuthController {
        +register()
        +login()
        +logout()
    }
    class ItemController {
        +listItems()
        +getItem()
    }
    class CartController {
        +getCart()
        +addItem()
        +removeItem()
    }
    class CheckoutController {
        +checkout()
    }
    class AdminController {
        +getSales()
        +updateCustomer()
        +adjustStock()
    }

    class AuthService
    class CatalogService
    class CartService
    class OrderService
    class AdminService
    class PaymentClient

    class UserDao {
        <<interface>>
    }
    class ItemDao {
        <<interface>>
    }
    class CartDao {
        <<interface>>
    }
    class OrderDao {
        <<interface>>
    }
    class JdbcItemDao

    AuthController --> AuthService
    ItemController --> CatalogService
    CartController --> CartService
    CheckoutController --> OrderService
    AdminController --> AdminService

    AuthService --> UserDao
    CatalogService --> ItemDao
    CartService --> CartDao
    OrderService --> OrderDao
    OrderService --> ItemDao
    OrderService --> PaymentClient
    AdminService --> OrderDao
    AdminService --> UserDao

    JdbcItemDao ..|> ItemDao

    note for JdbcItemDao "Every DAO interface has a Jdbc... class\nthat holds its SQL (JdbcUserDao, JdbcCartDao, ...)"
    note for PaymentClient "Calls the separate payment service"
```

## 2. Domain model

```mermaid
classDiagram
    direction LR

    class User {
        +id
        +email
        +passwordHash
        +role
    }
    class Address {
        +id
        +street
        +city
        +postalCode
    }
    class Item {
        +id
        +name
        +brand
        +price
        +quantity
    }
    class Category {
        +id
        +name
    }
    class CartItem {
        +quantity
    }
    class Order {
        +id
        +status
        +total
    }
    class OrderItem {
        +unitPrice
        +quantity
    }

    User "1" --> "*" Address
    User "1" --> "*" CartItem
    User "1" --> "*" Order
    Category "1" --> "*" Item
    CartItem "*" --> "1" Item
    Order "1" *-- "1..*" OrderItem
    OrderItem "*" --> "1" Item
```

## Design patterns

| Pattern | Where |
|---|---|
| **MVC** | React views → controllers → services → models |
| **DAO** | DAO interfaces, each implemented by a `Jdbc...Dao` class that holds all the SQL |
| **Singleton** | `config/DataSourceConfig` creates one shared database connection pool (a Spring singleton bean), used by every DAO. Its size and timeout are set per profile or by environment variable |
| **Abstract Factory** | `dao/DaoFactory` creates the whole family of DAOs. `JdbcDaoFactory` makes the PostgreSQL versions; `dao/DaoConfig` picks the factory from `app.dao.implementation`, so services never depend on the storage |
| **Facade** | `OrderService.checkout()` runs the whole checkout (stock check, payment, order, stock update) in one call |
