# Exercise 9 – Spring Security: Users from the Database & Owner Checks

**Goal:** In Exercise 8 the users who could log in lived in memory, and a user who registered couldn't log in at all. Now Spring Security reads the users from the **`users` table**: every user has a **hashed password** and a **role**, and registration creates a real account. On top of that we add a third role, **SELLER**, and every product gets an **owner**. A seller can add products, but change only **their own**. An admin can still change everything.

**You will learn:** how to turn our `User` entity into a Spring Security user (`UserDetails`), how roles become `GrantedAuthority`, how a `UserDetailsService` loads users from the database, how a custom `AuthenticationProvider` checks a login, how to hash passwords at registration, how to check the **owner** of a row in a template with `#authorization.expression(...)` and `#authentication.name`, and how to call our own bean from `@PreAuthorize` (`@productSecurity.isOwner(#id, authentication.name)`).

---

## 1. What's new

| File | Purpose |
|------|---------|
| `model/enums/Role.java` | **new**: `ROLE_USER`, `ROLE_SELLER`, `ROLE_ADMIN`, each one is a `GrantedAuthority` |
| `model/User.java` | implements `UserDetails`, has a `role`. The password is a BCrypt hash and is never sent as JSON. |
| `service/UserService.java`, `service/impl/UserServiceImpl.java` | **new**: `loadUserByUsername` (for Spring Security), `register` (with a hashed password), `findByUsername` |
| `config/CustomUsernamePasswordAuthenticationProvider.java` | **new**: checks the login form against the `users` table with the `PasswordEncoder` |
| `config/WebSecurityConfig.java` | the in-memory users are commented out, the login goes through our provider |
| `model/exceptions/UsernameAlreadyExistsException.java` | **new**: registering a username that's taken |
| `web/controller/RegisterController.java` | registers through `UserService`, every new user gets `ROLE_USER` |
| `service/AuthService.java`, `service/impl/AuthServiceImpl.java` | `register` moved to `UserService`. `login` (used only by the servlet login) is unchanged. |
| `repository/UserRepository.java` | `findByUsernameIgnoreCase` |
| `bootstrap/DataHolder.java` | hashed passwords, a role for every user, two sellers, owners for the products |
| `model/Product.java` | **`owner`**: the user who added the product |
| `service/ProductService.java`, `ProductServiceImpl.java`, `ProductController.java`, `ProductRestController.java` | a new product's owner is the logged-in user |
| `config/ProductSecurity.java` | **new**: the bean `productSecurity` with `isOwner(productId, username)` |
| `ProductController.java`, `ProductRestController.java` | `@PreAuthorize` with the owner check |
| `templates/products.html` | an *Owner* column, and the buttons with `#authorization.expression` and `#authentication.name` |
| `templates/fragments/header.html` | a *SELLER* badge |

---

## 2. The big picture

Exercise 8:

```
POST /login → UsernamePasswordAuthenticationFilter → InMemoryUserDetailsManager (4 users in WebSecurityConfig)
```

Exercise 9:

```
POST /login  username=darko.sasanski&password=ds
   │
   ▼  UsernamePasswordAuthenticationFilter
   │
   ▼  CustomUsernamePasswordAuthenticationProvider.authenticate(...)
   │    └─ UserService.loadUserByUsername("darko.sasanski")   → our User from the users table (it is a UserDetails)
   │    └─ PasswordEncoder.matches("ds", user.getPassword())  → true
   ▼
the User and its role are stored in the SecurityContext (kept in the session) → redirect:/products
```

The filter, the session, `sec:authorize`, `@PreAuthorize` and `request.getRemoteUser()` from Exercise 8 stay the same. Only **where the users come from** changes.

---

## 3. Roles – `Role` implements `GrantedAuthority`

```java
public enum Role implements GrantedAuthority {
    ROLE_USER, ROLE_SELLER, ROLE_ADMIN;

    @Override
    public String getAuthority() {
        return name();
    }
}
```

- Spring Security doesn't know our enum. It knows **`GrantedAuthority`**: something with a name, returned by `getAuthority()`.
- The names start with **`ROLE_`**, because `hasRole('ADMIN')` looks for the authority `ROLE_ADMIN` (Exercise 8). In `@PreAuthorize`, `sec:authorize` and `WebSecurityConfig` we still write `hasRole('ADMIN')`, without the prefix.
- In the database the role is saved as text, `ROLE_ADMIN`, thanks to `@Enumerated(EnumType.STRING)`. Without it, JPA saves the position in the enum (`0`, `1`, `2`), and adding a role in the middle would change everyone's role.

---

## 4. `User` implements `UserDetails`

`UserDetails` is what Spring Security calls a user: a username, a password and authorities. Instead of copying our entity into Spring's `User` (as in Exercise 8), our entity **is** a `UserDetails`:

```java
@Data
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User implements UserDetails {
    @Id
    private String username;

    @JsonIgnore
    private String password;

    private String name;

    private String surname;

    @Enumerated(EnumType.STRING)
    @ColumnDefault("'ROLE_USER'")
    private Role role;

    // ...

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(role);
    }
}
```

- `getUsername()` and `getPassword()` are required by `UserDetails`. Lombok (`@Data`) already writes them, so we only add `getAuthorities()`: the list of roles, here one role per user.
- `UserDetails` also has `isAccountNonExpired()`, `isAccountNonLocked()`, `isCredentialsNonExpired()` and `isEnabled()`. In Spring Security 7 they have a default that returns `true`, so we don't have to write them. Override `isEnabled()`, for example, to block a user without deleting them.
- `@JsonIgnore` on the password: in this exercise a product gets an owner, and the REST API returns products with their owner as JSON. Without `@JsonIgnore` the password hash would be in the response.
- `@ColumnDefault("'ROLE_USER'")`: like `active` in Exercise 7, it lets `ddl-auto=update` (the `prod` profile) add the column to a `users` table that already has rows.

---

## 5. Loading users – `UserService` and `UserDetailsService`

```java
public interface UserService extends UserDetailsService {
    User findByUsername(String username);

    User register(String username, String password, String repeatPassword, String name, String surname, Role role);
}
```

`UserDetailsService` has one method, `loadUserByUsername`. That's how Spring Security finds the user who logs in:

```java
@Override
public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    return this.userRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new UsernameNotFoundException(username));
}
```

- Our `User` is a `UserDetails`, so we return the entity as it is.
- `findByUsernameIgnoreCase` keeps the login case-insensitive, as in Exercise 7 and 8: `Darko.Sasanski` logs in as `darko.sasanski`.
- `UsernameNotFoundException` is a Spring Security exception. The login fails and the user goes to `/login?error`.

### Registration

```java
// Business logic rule: the username must be free
if (this.userRepository.findByUsernameIgnoreCase(username).isPresent()) {
    throw new UsernameAlreadyExistsException(username);
}

// Store the BCrypt hash, never the password itself
return this.userRepository.save(new User(username, this.passwordEncoder.encode(password), name, surname, role));
```

and in `RegisterController`:

```java
// Every new user gets the USER role. Users don't choose their own role (anyone could pick ADMIN).
this.userService.register(username, password, repeatPassword, name, surname, Role.ROLE_USER);
```

The role is decided by the server, not by the form. A field like `<select name="role">` would let anyone register as an admin: the browser sends whatever the user picks, or whatever they type into the request themselves.

---

## 6. Checking the login – `CustomUsernamePasswordAuthenticationProvider`

An **`AuthenticationProvider`** answers one question: *are this username and password correct?* `UsernamePasswordAuthenticationFilter` (the filter behind `formLogin`) asks it for every `POST /login`.

```java
@Component
public class CustomUsernamePasswordAuthenticationProvider implements AuthenticationProvider {
    // UserService and PasswordEncoder injected through the constructor

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        // What the user typed in the login form
        String username = authentication.getName();
        String password = authentication.getCredentials().toString();

        if (username.isBlank() || password.isBlank()) {
            throw new BadCredentialsException("Empty credentials!");
        }

        // Throws UsernameNotFoundException if there is no such user
        UserDetails userDetails = this.userService.loadUserByUsername(username);

        // Hash the typed password and compare it with the stored hash
        if (!this.passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new BadCredentialsException("Password is incorrect!");
        }

        // The logged-in user: the User from the database and its roles
        return new UsernamePasswordAuthenticationToken(userDetails, userDetails.getPassword(), userDetails.getAuthorities());
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
```

- **Input:** an `Authentication` with what was typed. `getName()` is the username, `getCredentials()` the password, still in plain text.
- **Output:** a new, *authenticated* `Authentication`. Its **principal** is our `User`, and its authorities are the user's roles. Spring Security stores it in the `SecurityContext` and the session. From then on `sec:authentication="name"`, `#authentication.name` and `request.getRemoteUser()` all return `user.getUsername()`.
- **Wrong login:** throw an `AuthenticationException` (`BadCredentialsException`, `UsernameNotFoundException`). Spring Security catches it and redirects to `failureUrl("/login?error")`.
- **`supports`:** a provider says which kind of login it handles. The login form creates a `UsernamePasswordAuthenticationToken`.

The provider is registered in `WebSecurityConfig`. The `userDetailsService()` method with the 4 in-memory users from Exercise 8 stays in the class, but **commented out**, so you can compare the two ways:

```java
http
        // ... the same rules, formLogin, logout and exceptionHandling as in Exercise 8
        // The login form is checked by our provider: the users table and the PasswordEncoder
        .authenticationProvider(this.authenticationProvider);
```

> 💡 **Do we need our own provider?** Not strictly. If there is a `UserDetailsService` bean and a `PasswordEncoder` bean, Spring Security builds a `DaoAuthenticationProvider` that does the same two steps. Writing the provider ourselves shows what happens at login, and it's the place to add extra rules (block a user, count failed logins, log in with an e-mail instead of a username).

Because there is now an `AuthenticationProvider` bean, Spring Security prints a warning at startup: *Global AuthenticationManager configured with an AuthenticationProvider bean. UserDetailsService beans will not be used…* That's exactly what we want: our provider uses the `UserService` itself.

---

## 7. The users in `DataHolder`

```java
// The users come before the products, because a product has an owner.
if (this.userRepository.count() == 0) {
    this.userRepository.save(new User("elena.atanasoska", this.passwordEncoder.encode("ea"), "Elena", "Atanasoska", Role.ROLE_USER));
    // ...
    this.userRepository.save(new User("seller1", this.passwordEncoder.encode("seller1"), "Seller", "One", Role.ROLE_SELLER));
    this.userRepository.save(new User("seller2", this.passwordEncoder.encode("seller2"), "Seller", "Two", Role.ROLE_SELLER));
    this.userRepository.save(new User("admin", this.passwordEncoder.encode("admin"), "Admin", "Admin", Role.ROLE_ADMIN));
}
```

| Username | Password | Role | Owns |
|----------|----------|------|------|
| `elena.atanasoska` | `ea` | `USER` | – |
| `darko.sasanski` | `ds` | `USER` | – |
| `bojana.marojevikj` | `bm` | `USER` | – |
| `seller1` | `seller1` | `SELLER` | *Sneakers 1*, *Sneakers 2* |
| `seller2` | `seller2` | `SELLER` | *Sneakers 3* |
| `admin` | `admin` | `ADMIN` | – |

Open the H2 console (`/h2`, as admin) and look at the `USERS` table: the passwords are hashes like `$2a$10$...`, and two users with the same password have different hashes (the salt, Exercise 8).

The `users` table is now the only place with users. The in-memory users in `WebSecurityConfig` are commented out, so there's no second copy that has to be kept in sync.

> ⚠️ **`prod` profile:** a PostgreSQL database from earlier exercises still has plain text passwords. They don't match a BCrypt hash, so those users can't log in. Register them again, or put hashed passwords in the table.

### The servlet login from Exercise 3

`/servlet/login` and `AuthService.login` are left as they were. That login compares the password in the query (`... and u.password = :password`), so it doesn't match the hashed passwords: the same password hashes differently every time, and a hash can only be checked with `passwordEncoder.matches`. It stays only as the example from the earlier exercises. The application logs in through Spring Security.

---

## 8. The product owner and the SELLER role

```java
// The user who added the product. A SELLER can change only their own products.
@ManyToOne
private User owner;
```

Many products can have the same owner: `@ManyToOne`, like `category` and `manufacturer`. The `product` table gets an `owner_username` column.

The owner is set when the product is created. It's **the logged-in user**, never a field in the form (otherwise anyone could create a product in someone else's name):

```java
// ProductController
this.productService.create(form.name(), form.price(), form.quantity(), form.level(),
        form.categoryId(), form.manufacturerId(), request.getRemoteUser());

// ProductServiceImpl.create
// The logged-in user who adds the product becomes its owner
User owner = this.userService.findByUsername(ownerUsername);
Product product = new Product(name, price, quantity, level, category, manufacturer, owner);
```

The REST API does the same in `POST /api/products`. When the admin adds a product, the admin is its owner. Editing a product doesn't change its owner.

**Who can do what:**

| | USER | SELLER | ADMIN |
|---|---|---|---|
| See products, use the shopping cart | ✔ | ✔ | ✔ |
| Add a product | | ✔ | ✔ |
| Edit, activate/deactivate, delete a product | | only **their own** | every product |
| Categories and manufacturers | | | ✔ |

---

## 9. The owner check in the template – `#authorization` and `#authentication`

In Exercise 8 a role was enough to decide if the buttons are shown:

```html
<th:block sec:authorize="hasRole('ADMIN')">
```

Now it depends on **the product in this row** too: a seller sees the buttons only next to their own products. `sec:authorize` can only check the user, it doesn't see the Thymeleaf variable `product`. So we write a normal `th:if` and get the security parts from two objects that the Spring Security dialect adds to Thymeleaf:

```html
<th:block th:if="${#authorization.expression('hasRole(''ADMIN'')')
        or (#authorization.expression('hasRole(''SELLER'')')
            and product.owner?.username == #authentication.name)}">
    <!-- Edit, Activate/Deactivate, Delete -->
</th:block>
```

Read it as: *show the buttons if the user is an admin, or if the user is a seller and the owner of this product is the logged-in user.*

- **`#authorization.expression('...')`** evaluates a Spring Security expression, the same one you'd write in `sec:authorize`, and returns `true` or `false`. So it can be combined with other conditions using `and` and `or`.
- **`''`** is a `'` inside a `'...'` text. The expression is the text `hasRole('ADMIN')`, written inside `'...'`, so its own quotes are doubled: `'hasRole(''ADMIN'')'`.
- **`#authentication`** is the `Authentication` of the logged-in user (the same object `sec:authentication` reads). `#authentication.name` is the username.
- **`product.owner?.username`**: the `?.` (safe navigation) returns `null` for a product without an owner instead of throwing an error. `null == 'seller1'` is `false`, so nobody but the admin sees the buttons for it.

The *Add new product* button only needs a role, so `sec:authorize` is enough:

```html
<a class="btn btn-primary add-product-btn" th:href="@{/products/add-form}"
   sec:authorize="hasAnyRole('ADMIN', 'SELLER')">
```

> ⚠️ As in Exercise 8: **the template only hides the buttons.** Anyone can still send `POST /products/delete/3` by hand. The server check is next.

---

## 10. The owner check on the server – a security bean in `@PreAuthorize`

`@PreAuthorize("hasRole('ADMIN')")` only knows the user. To check the owner, Spring has to look at the product in the database. We put that in our own bean:

```java
// A bean that @PreAuthorize can call by its name: @productSecurity.isOwner(#id, authentication.name)
@Component("productSecurity")
public class ProductSecurity {
    // ProductRepository injected through the constructor

    // Is the user with this username the owner of the product with this id?
    // A product that doesn't exist, or has no owner, belongs to nobody.
    public boolean isOwner(Long productId, String username) {
        return this.productRepository.findById(productId)
                .map(product -> product.getOwner() != null
                        && product.getOwner().getUsername().equals(username))
                .orElse(false);
    }
}
```

and call it from `@PreAuthorize`:

```java
// ADMIN can change every product, a SELLER only their own.
@GetMapping("/edit-form/{id}")
@PreAuthorize("hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))")
public String getEditProductPage(@PathVariable Long id, Model model) { ... }
```

The expression has three new parts:

| Part | Meaning |
|------|---------|
| `@productSecurity` | **a bean by its name**. `@Component("productSecurity")` gives the bean that name. Any public method of the bean can be called. |
| `#id` | **a parameter of the method**, by its name: the `id` from `@PathVariable Long id`. (It works because Spring Boot compiles with `-parameters`, which keeps the parameter names.) |
| `authentication.name` | the logged-in user's username. `authentication` is the current `Authentication`, no `#` in front of it. |

The rule matches the template: **admin**, or **seller and owner**. The `hasRole('SELLER')` part keeps the two in sync: if a seller is later changed to a plain user, they lose access to their old products too.

| Method | Rule |
|--------|------|
| `getAddProductPage`, `createProduct`, REST `POST` | `hasAnyRole('ADMIN', 'SELLER')` |
| `getEditProductPage`, `updateProduct`, `deleteProduct`, `toggleProductStatus`, REST `PUT` and `DELETE` | `hasRole('ADMIN') or (hasRole('SELLER') and @productSecurity.isOwner(#id, authentication.name))` |
| Categories and manufacturers | `hasRole('ADMIN')`, unchanged |

A seller who opens someone else's product gets **403** and our *Access denied* page from Exercise 8.

> 💡 **Why a separate bean?** The expression could call `ProductService` directly, but a small bean whose name says what it checks (`productSecurity.isOwner`) keeps the security rules in one place and reads well in the annotation. It's also easy to test on its own.

---

## 11. Running & testing

1. Start the application (`dev`).
2. **Register** a new user, then log in with it: it works now. In the H2 console (log in as admin) the new row in `USERS` has a hashed password and the role `ROLE_USER`.
3. Register the same username again, also in other letters (`DARKO.SASANSKI`): *User with username … already exists.*
4. Log in as `darko.sasanski` / `ds` (a **USER**): no *Add*, *Edit*, *Delete* or *Activate*/*Deactivate*. `/products/add-form` → *Access denied*.
5. Log in as `seller1` / `seller1`: the header shows *SELLER*. The *Owner* column shows who owns what. The buttons are next to *Sneakers 1* and *Sneakers 2*, not next to *Sneakers 3*.
6. As `seller1`, open `/products/edit-form/3` (owned by `seller2`) by hand: *Access denied*. Edit *Sneakers 1*: it works.
7. As `seller1`, add a product: its owner is `seller1`, and the buttons are next to it.
8. Log in as `seller2`: only *Sneakers 3* has buttons.
9. Log in as `admin`: all buttons everywhere, also for products without an owner.
10. The REST API with a seller's session cookie: `DELETE /api/products/2` as `seller2` → 403. `GET /api/products/1` shows the owner, without a password.

---

## 12. Key concepts

1. **`UserDetails`** is a user for Spring Security: username, password, authorities. Our `User` entity implements it.
2. **`GrantedAuthority`** is a permission with a name. Our `Role` enum implements it, the names start with `ROLE_`.
3. **`UserDetailsService.loadUserByUsername`** finds a user. Ours reads the `users` table.
4. **An `AuthenticationProvider`** checks a login: load the user, compare the password with `PasswordEncoder.matches`, return an authenticated `Authentication`, or throw an `AuthenticationException`.
5. **Passwords are hashed when they are saved** (registration, `DataHolder`) and compared with `matches`, never with `=` in a query.
6. **The role is set by the server.** A new user always gets `ROLE_USER`. The owner of a new product is always the logged-in user.
7. **`#authorization.expression('...')`** runs a security expression inside a Thymeleaf condition, so it can be combined with page data. **`#authentication.name`** is the logged-in user.
8. **`@PreAuthorize` can call beans** (`@productSecurity.isOwner(...)`) and use method parameters (`#id`), so it can check things in the database, like the owner of a row.
9. **Hide in the template, check on the server**, with the same rule in both places.

---

## 13. Common problems

| Symptom | Fix |
|---------|-----|
| Correct password, but still `/login?error` | The password in the table isn't a BCrypt hash. Save `passwordEncoder.encode(...)`, in `DataHolder` and in `register`. |
| A registered user can't log in, the log says *Encoded password does not look like BCrypt* | `register` saves the plain password. Use `passwordEncoder.encode(password)`. |
| `hasRole('ADMIN')` is always `false` for the admin | The enum constant has no prefix (`ADMIN` instead of `ROLE_ADMIN`), or `getAuthorities()` returns an empty list. |
| Every user has the wrong role after a new role was added to the enum | The role is saved as a number. Add `@Enumerated(EnumType.STRING)`. |
| `NullPointerException` in `getAuthorities()` | A row in `users` has no role (`prod`, a table from an earlier exercise). `@ColumnDefault("'ROLE_USER'")` fills new columns. Set the role of old rows by hand. |
| The JSON from `/api/products` contains a password hash | `@JsonIgnore` is missing on `User.password`. |
| *NoSuchElementException* in `DataHolder` at startup | The products are saved before the users, so `findById("seller1")` finds nothing. Save the users first. |
| *No bean named 'productSecurity' available* | The bean name in `@Component("productSecurity")` doesn't match the name after `@` in the expression. |
| *The given id must not be null* when a seller edits | `#id` is `null`: the method parameter isn't called `id`, or the code is compiled without `-parameters`. Use the name of the method parameter. |
| The seller sees the buttons, but gets *Access denied* (or the other way round) | The rule in `products.html` and in `@PreAuthorize` isn't the same. |
| *Parse error* in `products.html` at `hasRole('ADMIN')` | Inside `#authorization.expression('...')` the quotes are doubled: `'hasRole(''ADMIN'')'`. |
| Startup warning *Global AuthenticationManager configured with an AuthenticationProvider bean* | Expected: we use our own provider, which calls the `UserService` itself. |

---

## 14. Try it yourself

1. **Become a seller:** add a page for the admin that lists all users and changes a user's role (`USER` ↔ `SELLER`). Protect it with `hasRole('ADMIN')`.
2. **My products:** add a filter *Only my products* to the products page for sellers. Use `request.getRemoteUser()` and a `filterEquals` on `owner.username` in the `Specification`.
3. **Block a user:** add a `boolean enabled` field to `User` and return it from `isEnabled()`. Check it in the provider (or use `DaoAuthenticationProvider`, which checks it for you). A blocked user can't log in.
4. **Without our provider:** remove `CustomUsernamePasswordAuthenticationProvider` and `.authenticationProvider(...)`. Log in again: Spring Security now builds a `DaoAuthenticationProvider` from the `UserService` and the `PasswordEncoder` beans. What changed? What didn't?
5. **Owners for manufacturers:** add an `owner` to `Manufacturer` and a `ManufacturerSecurity` bean, so a seller can edit only the manufacturers they added.
6. **Show your role:** in the header, show the role of the logged-in user with `sec:authentication="principal.role"`. (The principal is our `User` now, so its own fields are available.)
