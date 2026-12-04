# Exercise 8 – Spring Security: Login, Roles & Access Control

**Goal:** Replace the login we built by hand (the `LoginFilter` from Exercise 3 and the `user` in the session) with **Spring Security**. Users log in through Spring Security's form login, every page except the home page and registration needs a login, and only an **admin** can add, edit, delete or deactivate. The pages hide what a user isn't allowed to do, the server refuses it anyway, and a forbidden request shows our own *Access denied* page.

**You will learn:** what Spring Security adds to an application, how passwords are hashed with BCrypt, how a `SecurityFilterChain` decides which URLs are public, how form login and logout work, what a `UserDetailsService` is (with users kept in memory for now), how to get the logged-in user in a controller, how to show or hide parts of a page with `sec:authorize`, how `@PreAuthorize` protects controller methods, and the difference between **401** and **403**.

---

## 1. What's new

| File | Purpose |
|------|---------|
| `pom.xml` | `spring-boot-starter-security`, `thymeleaf-extras-springsecurity6` and `spring-boot-starter-security-test` |
| `Wp2026Application.java` | a `PasswordEncoder` bean (BCrypt) |
| `config/WebSecurityConfig.java` | **new**: which URLs are public, form login, logout, the users and their roles, the access denied page |
| `web/controller/LoginController.java` | only shows the login page. Spring Security checks the username and password. |
| `web/controller/LogoutController.java` | **deleted**: Spring Security handles `/logout` |
| `web/filter/LoginFilter.java` | only active with the `servlet` profile: Spring Security does its job now |
| `web/controller/ShoppingCartController.java` | the user comes from Spring Security (`request.getRemoteUser()`), not from the session |
| `web/controller/HomeController.java` | `/access-denied` |
| `web/controller/*Controller.java`, `web/rest/ProductRestController.java` | `@PreAuthorize("hasRole('ADMIN')")` on every add, edit, delete and toggle |
| `bootstrap/DataHolder.java` | an `admin` row in the `users` table, for the admin's shopping cart |
| `templates/fragments/header.html`, `home.html` | `sec:authorize` and `sec:authentication` instead of `session.user` |
| `templates/products.html`, `categories.html`, `manufacturers.html` | the admin buttons only for admins |
| `templates/login.html` | messages for `?error` and `?logout` |
| `templates/access-denied.html` | **new**: the 403 page |

---

## 2. Adding Spring Security

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.thymeleaf.extras</groupId>
    <artifactId>thymeleaf-extras-springsecurity6</artifactId>
</dependency>

<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

- `spring-boot-starter-security` adds Spring Security (version 7 in Spring Boot 4).
- `thymeleaf-extras-springsecurity6` adds the `sec:` attributes to Thymeleaf (§7). The name still says *6*, and it is the right one for Spring Security 7 as well. Spring Boot manages its version.
- `spring-boot-starter-security-test` brings test helpers like `@WithMockUser`, for later.

**Try it first with only the starter.** Without any configuration of our own, Spring Security locks the whole application:

- every URL redirects to a login page that Spring Security generates itself (`/login`):

  ![Spring Security's generated login page](../images/spring-default-login-form.png)

- there is one user, `user`, with a random password printed in the log at startup:

  ![The generated password in the startup log](../images/spring-default-user-password.png)

That's a safe default, but not what we want. The rest of the exercise replaces it with our own rules, our own login page and our own users.

> 💡 Spring Security works as a chain of **filters** in front of the `DispatcherServlet`, the same idea as our `LoginFilter` from Exercise 3. A request passes the security filters first. Only if they let it through does it reach a controller.

---

## 3. Passwords – `PasswordEncoder` and BCrypt

```java
@SpringBootApplication
@ServletComponentScan
public class Wp2026Application {
    ...
    // Hashes passwords with BCrypt (strength 10 = 2^10 rounds). Used by WebSecurityConfig for the users.
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
}
```

- A password is never stored as plain text, only as a **hash**. A hash can't be turned back into the password. To check a login, Spring Security hashes what the user typed and compares the two hashes (`passwordEncoder.matches(raw, hash)`).
- **BCrypt** adds a random *salt* to every password, so the same password gives a different hash every time:
  ```
  $2a$10$N9qo8uLOickgx2ZMRZoMye...   ← "ds"
  $2a$10$7EqJtq98hPqEX7fNZaFWoO...   ← "ds" again
  ```
  `$2a$` is the BCrypt version and `10` the strength. Each step up doubles the work, which makes guessing passwords slow.
- The bean lives in the application class, not in `WebSecurityConfig`, because `WebSecurityConfig` itself needs it in its constructor. A bean can't be injected into the class that creates it.

---

## 4. The security configuration – `SecurityFilterChain`

```java
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {
    private final PasswordEncoder passwordEncoder;
    ...

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin)
                )
                // The rules are checked from top to bottom, the first one that matches wins
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/", "/home", "/register", "/error").permitAll()
                        .requestMatchers("/h2/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .permitAll()
                        .failureUrl("/login?error")
                        .defaultSuccessUrl("/products", true)
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .clearAuthentication(true)
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .logoutSuccessUrl("/login?logout")
                );

        return http.build();
    }
}
```

### Which URLs need what – `authorizeHttpRequests`

| Rule | Meaning |
|------|---------|
| `permitAll()` | everyone, logged in or not |
| `authenticated()` | any logged-in user |
| `hasRole("ADMIN")` | only users with the role `ADMIN` |
| `anyRequest()` | every URL that no rule above matched |

- The rules are checked **in order** and the **first match wins**. `anyRequest()` must be the last one. Put it first and nothing after it is ever checked.
- `/error` is public, so an error on a public page shows Spring's error page instead of redirecting to the login.
- `/h2/**` is the H2 console. It shows the whole database, so only admins get it.

### Login – `formLogin`

- `loginPage("/login")`: use **our** page, not the generated one. `permitAll()` makes the page reachable without a login (otherwise: an endless redirect to the login page).
- `failureUrl("/login?error")`: a wrong username or password goes back to the login page with `?error`.
- `defaultSuccessUrl("/products", true)`: after a successful login, always go to the products. With `false`, Spring Security would go back to the page the user originally wanted.

**Who checks the password now?** Spring Security, not our controller. A `POST /login` is caught by a security filter *before* it reaches any controller:

```
POST /login  username=darko.sasanski&password=ds
   │
   ▼  UsernamePasswordAuthenticationFilter
   │    └─ UserDetailsService.loadUserByUsername("darko.sasanski")   → the user and the password hash
   │    └─ PasswordEncoder.matches("ds", hash)                        → true
   ▼
the user is stored in the SecurityContext (kept in the session) → redirect:/products
```

That's why the `POST` method in `LoginController` was deleted. It would never be called. Only the page is left:

```java
@Controller
@RequestMapping("/login")
public class LoginController {

    // Only the page. Spring Security handles POST /login (the username and password) itself.
    @GetMapping
    public String getLoginPage(Model model) {
        model.addAttribute("bodyContent", "login");
        return "master-template";
    }
}
```

The form in `login.html` doesn't change. It must send `POST /login` with the fields **`username`** and **`password`**: those are the names Spring Security reads. The error message comes from the URL now:

```html
<div class="alert alert-danger" th:if="${param.error}">Invalid username or password.</div>
<div class="alert alert-info" th:if="${param.logout}">You have been logged out.</div>
```

`${param.error}` reads the query parameter `error` (the same as `?registered` from before).

### Logout – `logout`

`/logout` forgets the user (`clearAuthentication`), throws the session away (`invalidateHttpSession`), deletes the session cookie (`deleteCookies("JSESSIONID")`) and redirects to `/login?logout`. Our `LogoutController` did the same by hand and is deleted.

### Our `LoginFilter` from Exercise 3

It still looks for `user` in the session, which nobody sets any more, so it would send every request back to the login page. It's switched off with a profile:

```java
@WebFilter(filterName = "auth-filter", urlPatterns = "/*", ...)
// Replaced by Spring Security in Exercise 8. Only active with the "servlet" profile.
@Profile("servlet")
public class LoginFilter implements Filter { ... }
```

`@ServletComponentScan` respects `@Profile`, so the filter is only registered when the `servlet` profile is active. The code stays in the project as a reference.

### CSRF and frames

- **CSRF** (*Cross-Site Request Forgery*): another site makes the user's browser send a request to our site, for example a hidden form that posts to `/products/delete/1`. The browser sends our session cookie along, so the request looks like the user's. The protection is a secret **CSRF token** in every form that the other site can't know. Spring Security turns it on by default, and Thymeleaf adds the token to every `th:action` POST form automatically.
- We turn it **off** to keep this exercise simple: with CSRF on, logout must be a `POST` (our header has a plain link), the H2 console needs an exception, and the REST API would need the token on every `POST`, `PUT` and `DELETE`. **A real application keeps CSRF on.**
- `frameOptions(...sameOrigin)`: Spring Security forbids showing our pages inside `<iframe>`s (protection against *clickjacking*). The H2 console is built from frames, so we allow frames from our own site.

---

## 5. Users in memory – `UserDetailsService`

Spring Security finds users through a **`UserDetailsService`**: one method, `loadUserByUsername(username)`, that returns the user with the password hash and the roles. For now, the users live in memory:

```java
// The users who can log in, kept in memory. The passwords are stored as BCrypt hashes.
// The same usernames exist in the users table (DataHolder), because the shopping cart belongs to a User.
@Bean
public UserDetailsService userDetailsService() {
    UserDetails elena = User.builder()
            .username("elena.atanasoska")
            .password(this.passwordEncoder.encode("ea"))
            .roles("USER")
            .build();
    ...
    UserDetails admin = User.builder()
            .username("admin")
            .password(this.passwordEncoder.encode("admin"))
            .roles("ADMIN")
            .build();

    return new InMemoryUserDetailsManager(elena, darko, bojana, admin);
}
```

| Username | Password | Role |
|----------|----------|------|
| `elena.atanasoska` | `ea` | `USER` |
| `darko.sasanski` | `ds` | `USER` |
| `bojana.marojevikj` | `bm` | `USER` |
| `admin` | `admin` | `ADMIN` |

- `User` here is `org.springframework.security.core.userdetails.User`, **not** our entity `model.User`. Watch the import.
- `.roles("ADMIN")` gives the authority **`ROLE_ADMIN`**. `hasRole('ADMIN')` checks exactly that, and adds the `ROLE_` prefix itself.
- `InMemoryUserDetailsManager` ignores the case of the username: `Darko.Sasanski` logs in as `darko.sasanski`. The password stays case-sensitive.
- The shopping cart belongs to an entity `User` from the database. That's why `DataHolder` also has an `admin` row:
  ```java
  this.userRepository.save(new User("admin", "admin", "Admin", "Admin"));
  ```

> ⚠️ **Registration doesn't let you log in yet.** `/register` still saves the user to the `users` table, but Spring Security only looks in memory. The new user can't sign in. In **Exercise 9** a `UserDetailsService` reads the users from the database, with hashed passwords and a role per user.

---

## 6. The logged-in user in a controller

Until now the controller took our `User` from the session. That attribute isn't set any more. Spring Security knows who is logged in:

```java
@GetMapping
public String getShoppingCartPage(HttpServletRequest request, Model model) {
    // The logged-in user comes from Spring Security, not from our own "user" session attribute
    String username = request.getRemoteUser();
    ShoppingCart shoppingCart = this.shoppingCartService.getActiveShoppingCart(username);
    ...
}
```

`request.getRemoteUser()` is the username of the logged-in user (`null` for an anonymous one). Other ways to get the same information:

| In the controller | Gives |
|-------------------|-------|
| `HttpServletRequest request` → `request.getRemoteUser()` | the username |
| `Principal principal` → `principal.getName()` | the username |
| `Authentication authentication` → `getName()`, `getAuthorities()` | the username and the roles |
| `SecurityContextHolder.getContext().getAuthentication()` | the same, from anywhere (e.g. a service) |

---

## 7. Security in the templates – `sec:authorize`

`thymeleaf-extras-springsecurity6` adds the `sec:` attributes. Declare the namespace on the top element, like `th:`:

```html
<header th:fragment="header" xmlns:th="http://www.thymeleaf.org"
        xmlns:sec="http://www.thymeleaf.org/extras/spring-security">
```

| Attribute | Shows the element… |
|-----------|--------------------|
| `sec:authorize="isAuthenticated()"` | only to logged-in users |
| `sec:authorize="isAnonymous()"` | only to visitors who aren't logged in |
| `sec:authorize="hasRole('ADMIN')"` | only to admins |
| `sec:authentication="name"` | writes the username into the element |

### The header

```html
<!-- The user comes from Spring Security now, not from session.user -->
<div class="d-flex align-items-center" sec:authorize="isAuthenticated()">
    <span class="badge text-bg-warning me-2" sec:authorize="hasRole('ADMIN')">ADMIN</span>
    <span class="navbar-text me-3" sec:authentication="name"></span>
    <a class="btn btn-outline-light btn-sm me-2" th:href="@{/shopping-cart}">...</a>
    <a class="btn btn-light btn-sm" th:href="@{/logout}">...</a>
</div>

<div class="d-flex" sec:authorize="isAnonymous()">
    <a class="btn btn-light btn-sm" th:href="@{/login}">...</a>
</div>
```

`home.html` uses the same two blocks for the welcome text.

> 💡 The in-memory users have only a username, no name and surname, so the header shows `darko.sasanski` instead of *Darko Sasanski*.

### The admin buttons

```html
<!-- Edit, activate/deactivate and delete: only for admins -->
<th:block sec:authorize="hasRole('ADMIN')">
    <a class="btn btn-sm btn-info edit-product" ...>Edit</a>
    <form ... th:action="@{/products/toggle-status/{id}(id=${product.id})}">...</form>
    <form ... th:action="@{/products/delete/{id}(id=${product.id})}">...</form>
</th:block>
...
<a class="btn btn-primary add-product-btn" th:href="@{/products/add-form}" sec:authorize="hasRole('ADMIN')">
```

On `categories.html` and `manufacturers.html` the whole *Actions* column only exists for admins, the `<th>` and the `<td>`. *Add to cart* stays for everyone.

**Is that enough?** Log in as `darko.sasanski` and type `/products/add-form` in the address bar. The form opens. The button was hidden, the URL still works. `sec:authorize` only changes what the page **shows**: it can't stop a request someone sends by hand, from the address bar, a saved link or a tool like Postman.

---

## 8. Method security – `@PreAuthorize`

The server has to check the role itself. `@EnableMethodSecurity` turns on security annotations on methods:

```java
@Configuration
@EnableWebSecurity
// Turns on @PreAuthorize on controller (and service) methods
@EnableMethodSecurity
public class WebSecurityConfig { ... }
```

and every admin action gets `@PreAuthorize`:

```java
@GetMapping("/add-form")
@PreAuthorize("hasRole('ADMIN')")
public String getAddProductPage(Model model) { ... }

@PostMapping("/delete/{id}")
@PreAuthorize("hasRole('ADMIN')")
public String deleteProduct(@PathVariable Long id) { ... }
```

The same on every add form, edit form, create, update, delete and toggle in `ProductController`, `CategoryController` and `ManufacturerController`, and on `create`, `update` and `delete` in `ProductRestController`. The list pages and the REST `GET`s stay open to every logged-in user.

- Before the method runs, Spring evaluates the expression for the current user. `true`: the method runs. `false`: the method **doesn't run** and the response is **403 Forbidden**.
- Without `@EnableMethodSecurity` the annotations are silently ignored.
- Other expressions: `isAuthenticated()`, `hasAnyRole('ADMIN', 'MANAGER')`, `#username == authentication.name`.

**URL rules or method rules?** Both protect the server:

| | `requestMatchers(...)` in `WebSecurityConfig` | `@PreAuthorize` on the method |
|---|---|---|
| Where | one place, by URL | next to the code it protects |
| Good for | whole areas: `/h2/**`, `/admin/**` | single actions, e.g. only the delete of a page |
| Works for | web requests | any Spring bean method, also a service called from several controllers |

**Both together with `sec:authorize`:** the page hides what the user can't do (a clean UI), and the server refuses it anyway (real security). Hiding a button alone is never security.

> 💡 Spring binds the request parameters **before** `@PreAuthorize` is checked. A `POST /categories` without `name` and `description` gets *400 Bad Request* even from a user, before the role is checked. With the fields filled in, the same user gets 403.

---

## 9. The access denied page

By default a 403 shows Spring Boot's *Whitelabel Error Page*. We show our own page inside the master template:

```java
// in WebSecurityConfig, after logout(...)
.exceptionHandling(exceptions -> exceptions
        .accessDeniedPage("/access-denied")
);
```

```java
// HomeController
// Shown by Spring Security (exceptionHandling().accessDeniedPage) when the user lacks the role.
// @RequestMapping, not @GetMapping: Spring Security forwards the original request here,
// so a forbidden POST (e.g. delete) arrives as a POST.
@RequestMapping("/access-denied")
public String getAccessDeniedPage(Model model) {
    model.addAttribute("bodyContent", "access-denied");
    return "master-template";
}
```

and `templates/access-denied.html` with the message, the status code and a *Go back* button.

- `accessDeniedPage` **forwards** to the page: the address bar keeps the original URL, and the status stays **403**.
- The forward keeps the original HTTP method. A user who presses a forbidden *Delete* sends a `POST`. With `@GetMapping("/access-denied")` that ends in *405 Method Not Allowed*. `@RequestMapping` accepts every method.
- The page is for **logged-in** users without the role. A visitor who isn't logged in isn't *forbidden*, just *unknown*: Spring Security sends them to the login page instead.

| Status | Meaning | Our app |
|--------|---------|---------|
| **401 Unauthorized** | we don't know who you are | redirect to `/login` |
| **403 Forbidden** | we know who you are, and you aren't allowed | the access denied page |

---

## 10. Running & testing

1. Start the application (`dev`).
2. **Not logged in:** `/` and `/register` open. `/products` redirects to `/login`.
3. Log in with a wrong password: back to the login page with *Invalid username or password*.
4. Log in as `darko.sasanski` / `ds`. The header shows the username, *Shopping cart* and *Logout*. There's no *Edit*, *Delete*, *Activate*/*Deactivate* or *Add new …* anywhere.
5. Add a product to the cart: the cart works with the user from Spring Security.
6. Type `/products/add-form` in the address bar: the *Access denied* page, status 403 (see it in the browser's *Network* tab).
7. Open `/h2`: also *Access denied*, from the URL rule this time.
8. Log out: back to the login page with *You have been logged out*. `/products` redirects to the login again.
9. Log in as `admin` / `admin`. The header shows the *ADMIN* badge, all buttons are back, and adding, editing, deleting and toggling work. `/h2` opens.
10. In the browser's developer tools, look at the `JSESSIONID` cookie before and after logging in: Spring Security gives you a **new** session ID at login (protection against *session fixation*).

---

## 11. Key concepts

1. **Spring Security** is a chain of filters in front of the controllers. It decides who you are (**authentication**) and what you may do (**authorization**).
2. **A `SecurityFilterChain`** holds the URL rules (`permitAll`, `authenticated`, `hasRole`), checked top to bottom, the first match wins.
3. **Form login:** Spring Security handles `POST /login` itself. Our controller only shows the page.
4. **A `UserDetailsService`** finds a user by username. `InMemoryUserDetailsManager` keeps the users in memory.
5. **Passwords are stored as hashes.** `BCryptPasswordEncoder` hashes them with a random salt, and `matches` checks a login.
6. **A role** `ADMIN` is the authority `ROLE_ADMIN`. `hasRole('ADMIN')` checks it.
7. **`sec:authorize`** hides parts of a page. It's for the UI, not for security.
8. **`@PreAuthorize`** with `@EnableMethodSecurity` checks the role before a method runs. That's what actually protects the action.
9. **401 vs 403:** not logged in (go to the login page) vs logged in without permission (the access denied page).

---

## 12. Common problems

| Symptom | Fix |
|---------|-----|
| Every page shows Spring's own login page, and the log prints *Using generated security password* | `WebSecurityConfig` is missing, isn't in a scanned package, or has no `@Configuration`. |
| *ERR_TOO_MANY_REDIRECTS* on `/login` | The login page itself needs a login. Add `.permitAll()` to `formLogin`. |
| Correct password, but still `/login?error` | The password wasn't encoded with the `PasswordEncoder`, or the form fields aren't named `username` and `password`. |
| Login always fails and the log says *Encoded password does not look like BCrypt* | A password was given as plain text in `.password("ds")`. Use `passwordEncoder.encode("ds")`. |
| At startup: *The dependencies of some of the beans in the application context form a cycle* | The `PasswordEncoder` bean is defined in `WebSecurityConfig` and injected into its constructor. Define it in another class (here: the application class). |
| Logged in, but every page redirects back to `/login` | The old `LoginFilter` is still active. Check the `@Profile("servlet")`. |
| `NullPointerException` in the shopping cart | The controller still reads `session.getAttribute("user")`. Use `request.getRemoteUser()`. |
| *UserNotFoundException* when the admin opens the cart | `admin` exists in memory, but not in the `users` table. Add it in `DataHolder`. |
| `sec:authorize` does nothing, everything is always shown | `thymeleaf-extras-springsecurity6` is missing from `pom.xml`. |
| `@PreAuthorize` does nothing, a user can still delete | `@EnableMethodSecurity` is missing. |
| At startup: *ROLE_ADMIN should not start with ROLE_ since ROLE_ is automatically prepended* | `.hasRole("ROLE_ADMIN")` in `WebSecurityConfig`. `hasRole` adds `ROLE_` itself: write `hasRole("ADMIN")`, or `hasAuthority("ROLE_ADMIN")`. |
| *405 Method Not Allowed* instead of the access denied page after a forbidden POST | `/access-denied` is a `@GetMapping`. Use `@RequestMapping`. |
| The H2 console is a blank page or shows *refused to connect* | `frameOptions(...sameOrigin)` is missing. |
| A user registers, but can't log in | Expected in this exercise: the users are in memory. Exercise 9 reads them from the database. |

---

## 13. Try it yourself

1. **A manager:** add a user `manager` with the role `MANAGER` who can add and edit products, but not delete them. Use `hasAnyRole('ADMIN', 'MANAGER')`.
2. **Different start pages:** after login, send admins to `/products` and users to `/home`. Look at `successHandler(...)` in `formLogin`.
3. **CSRF on:** remove `.csrf(...disable)`. Check that the forms still work (Thymeleaf adds the token, look for `_csrf` in the page source). Then turn the *Logout* link into a small `POST` form, and keep the H2 console working with `csrf(csrf -> csrf.ignoringRequestMatchers("/h2/**"))`.
4. **Who am I:** add `/me`, a page that shows the username and the roles from an `Authentication authentication` parameter.
5. **Protect the service, not the controller:** move `@PreAuthorize("hasRole('ADMIN')")` from `ProductController.deleteProduct` to `ProductServiceImpl.delete`. Check that both the web page and the REST API are still protected.
6. **Remember me:** add `.rememberMe(...)` with a checkbox named `remember-me` on the login page, so the login survives closing the browser.
