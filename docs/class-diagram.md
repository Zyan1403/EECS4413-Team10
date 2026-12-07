# Class diagram

The backend follows **MVC with a DAO layer**. Each layer only calls the one below it, and `LayeredArchitectureTest` fails the build if a class breaks that rule.

To export a diagram as an image for the report, paste its code block into [mermaid.live](https://mermaid.live).

## 1. Backend layers

Each controller calls services, each service calls DAO interfaces, and every DAO interface has a `Jdbc...Dao` class that holds the SQL. An arrow means "uses".

```mermaid
classDiagram
    direction LR

    class AuthController
    class AccountController
    class ItemController
    class CategoryController
    class CartController
    class CheckoutController
    class AdminOrderController
    class AdminCustomerController
    class AdminInventoryController

    class IdentityService
    class TokenService
    class AccountService
    class CatalogService
    class CategoryService
    class CartService
    class CheckoutService
    class CheckoutSignUpService
    class OrderService
    class SalesHistoryService
    class CustomerAdminService
    class InventoryService
    class PaymentGateway {
        <<interface>>
    }
    class HttpPaymentGateway

    class UserDao {
        <<interface>>
    }
    class AddressDao {
        <<interface>>
    }
    class PaymentMethodDao {
        <<interface>>
    }
    class CategoryDao {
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
    class InventoryLogDao {
        <<interface>>
    }

    AuthController --> IdentityService
    AccountController --> AccountService
    AccountController --> OrderService
    ItemController --> CatalogService
    CategoryController --> CategoryService
    CartController --> CartService
    CheckoutController --> CheckoutService
    CheckoutController --> CheckoutSignUpService
    AdminOrderController --> SalesHistoryService
    AdminCustomerController --> CustomerAdminService
    AdminInventoryController --> InventoryService

    IdentityService --> TokenService
    IdentityService --> UserDao
    IdentityService --> AddressDao
    IdentityService --> PaymentMethodDao
    AccountService --> UserDao
    AccountService --> AddressDao
    AccountService --> PaymentMethodDao
    CatalogService --> ItemDao
    CategoryService --> CategoryDao
    CartService --> CartDao
    CartService --> ItemDao
    CheckoutService --> CartService
    CheckoutService --> PaymentGateway
    CheckoutService --> OrderDao
    CheckoutService --> ItemDao
    CheckoutService --> InventoryLogDao
    CheckoutService --> UserDao
    CheckoutService --> AddressDao
    CheckoutService --> PaymentMethodDao
    CheckoutService --> CartDao
    CheckoutSignUpService --> IdentityService
    CheckoutSignUpService --> CartService
    CheckoutSignUpService --> TokenService
    OrderService --> OrderDao
    SalesHistoryService --> OrderDao
    SalesHistoryService --> UserDao
    CustomerAdminService --> AccountService
    CustomerAdminService --> OrderService
    CustomerAdminService --> UserDao
    InventoryService --> ItemDao
    InventoryService --> CategoryDao
    InventoryService --> InventoryLogDao
    InventoryService --> UserDao

    HttpPaymentGateway ..|> PaymentGateway

    note for HttpPaymentGateway "Calls the separate payment service over HTTP"
    note for ItemDao "Every DAO interface has a Jdbc...Dao class that holds its SQL\n(JdbcItemDao, JdbcUserDao, ...), created by JdbcDaoFactory"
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
| **Facade** | `CheckoutService` runs the whole checkout (stock check, payment, order, stock update, cart clearing) behind one transactional call |
| **Gateway** | `PaymentGateway` is the interface checkout uses to charge a card; `HttpPaymentGateway` calls the separate payment service, so the mock bank can be replaced or faked in tests |
