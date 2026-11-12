# Requirements checklist

Every customer and admin use case from the EECS 4413 project spec, one line each. Use it to plan pull requests, test before the demo (T80) and write the demo script (T90).

Tick a box only when the feature works end to end in the running app, not just in the API.
Items marked *(logged out)* must also work without signing in.

## Customer — account

- [ ] **C01** Register (sign up) with name, email and password
- [ ] **C02** Enter credit card info during registration
- [ ] **C03** Enter shipping address during registration
- [ ] **C04** Sign in with email and password
- [ ] **C05** Sign out
- [ ] **C06** View profile/account page with customer info
- [ ] **C07** Update customer info: name, credit card info, shipping address
- [ ] **C08** View purchase history on the profile page

## Customer — catalog

- [ ] **C09** List catalog items *(logged out)*
- [ ] **C10** Every item shows an image *(logged out)*
- [ ] **C11** Filter by category *(logged out)*
- [ ] **C12** Filter by brand *(logged out)*
- [ ] **C13** Filter by model *(logged out)*
- [ ] **C14** Search products by type, keyword etc. *(logged out)*
- [ ] **C15** Sort by price, ascending *(logged out)*
- [ ] **C16** Sort by price, descending *(logged out)*
- [ ] **C17** Sort by name, alphabetical *(logged out)*
- [ ] **C18** Open a product's details by clicking it (e.g. its image) *(logged out)*
- [ ] **C19** Product details show description, brand, price etc. *(logged out)*
- [ ] **C20** Product details show inventory (quantity remaining) *(logged out)*
- [ ] **C21** Browse the catalog by All, By Brand and By Category *(logged out)*

## Customer — shopping cart

- [ ] **C22** Add an item to the cart *(logged out)*
- [ ] **C23** View all cart items with their information, such as price *(logged out)*
- [ ] **C24** Increase or decrease an item's quantity *(logged out)*
- [ ] **C25** Remove an item from the cart *(logged out)*
- [ ] **C26** Total updates immediately as items are added, changed or removed *(logged out)*
- [ ] **C27** "Continue shopping" goes back to the store, and cart items are kept *(logged out)*
- [ ] **C28** "Checkout" button starts the purchase

## Customer — checkout

- [ ] **C29** Ordering more than an item's inventory shows an error and is rejected (at checkout or in the cart)
- [ ] **C30** If not logged in, prompt to log in with a password or create a new account
- [ ] **C31** New account at checkout: enter account name, password, default billing and shipping info
- [ ] **C32** New account at checkout keeps the selected cart items
- [ ] **C33** Logged in: saved billing (credit card) info is loaded
- [ ] **C34** Logged in: saved shipping address is loaded
- [ ] **C35** Choose to use the loaded card and address
- [ ] **C36** Choose to enter temporary billing and shipping info instead
- [ ] **C37** "Confirm order" button submits the order

## Customer — payment and order result

- [ ] **C38** Payment request goes to a mock payment service that accepts or denies it with a simple rule (e.g. deny every 3rd request)
- [ ] **C39** Payment accepted: show an order summary page
- [ ] **C40** Payment accepted: each product's inventory decreases by the quantity bought
- [ ] **C41** Payment accepted: the shopping cart is emptied
- [ ] **C42** Payment accepted: the order is added to purchase history
- [ ] **C43** Payment denied: show exactly "Credit Card Authorization Failed."
- [ ] **C44** Payment denied: let the user enter payment info again or quit

## Admin — sales history

- [ ] **A01** View sales history
- [ ] **A02** Filter sales history by customer
- [ ] **A03** Filter sales history by product
- [ ] **A04** Filter sales history by date
- [ ] **A05** View each order's details: user, products, price, quantity etc.

## Admin — customer accounts

- [ ] **A06** View customer accounts
- [ ] **A07** View a customer's info and purchase history
- [ ] **A08** Update a customer's info: credit card, shipping address etc.

## Admin — inventory

- [ ] **A09** View inventory
- [ ] **A10** View inventory history
- [ ] **A11** Change the quantity of an existing product (add or reduce stock)
- [ ] **A12** Add a new product with its quantity, description and details

## Architecture and quality (graded across the whole app)

- [ ] **Q01** Front end and back end clearly separated, communicating only through a web API
- [ ] **Q02** MVC with business logic separate from presentation
- [ ] **Q03** DAO pattern used for all database access
- [ ] **Q04** Back-end test cases (Postman/curl) for every endpoint
- [ ] **Q05** Robust to bad user input: validation and clear error messages, no crashes
- [ ] **Q06** Good coding style: modular, commented, readable

## Deliverables

- [ ] **D01** App runs from Docker on another machine, or is deployed to the cloud at a public address
- [ ] **D02** Source code on GitHub with TA access
- [ ] **D03** Design report, 10–15 pages
- [ ] **D04** Live presentation and demo

## Bonus features (only after everything above works)

Not required. Each extra feature can earn bonus marks.

- [ ] **B01** Extra design patterns (Singleton, Factory, Observer, Facade…)
- [ ] **B02** Payment as a separate REST web service
- [ ] **B03** Technology beyond the course (Spring Boot, React)
- [ ] **B04** Cart items kept after logging out and back in
- [ ] **B05** Wish list kept across logins
- [ ] **B06** Reviews and 5-star ratings
- [ ] **B07** Featured / bestseller products on the homepage, based on sales
- [ ] **B08** "Almost gone" label on low-stock items
- [ ] **B09** Confirmation email after checkout
- [ ] **B10** Encrypted (hashed) login information
- [ ] **B11** Admin sales summary with charts
- [ ] **B12** Admin sales report saved as a file (e.g. PDF)
- [ ] **B13** Admin uploads product images when adding items
- [ ] **B14** Admin changes the image of an existing product
- [ ] **B15** Admin approves rejected payments
- [ ] **B16** Chatbot for basic questions
- [ ] **B17** Product previews (sound demos for instruments)
- [ ] **B18** Pixel-art shop floor homepage (our own creative feature)
