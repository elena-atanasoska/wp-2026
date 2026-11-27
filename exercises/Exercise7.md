# Exercise 7 – Queries, Specifications, Pagination & Thymeleaf Layouts

**Goal:** Now that the data lives in a database, ask it better questions: case-insensitive search with query methods, a hand-written JPQL query with `@Query`, a product filter that combines any number of fields with Specifications, and pagination. On the view side, remove the header and footer that every template repeats by moving them into one master template.

**You will learn:** the `IgnoreCase` keyword in query methods, how to write JPQL with `@Query` and `@Param`, what a `Specification` is and how `JpaSpecificationExecutor` uses it, how `Page`, `Pageable` and `PageRequest` work, how Thymeleaf fragments and a master template work (`th:fragment`, `th:replace`, `~{…}`), and what a soft delete is.

---

## 1. What's new

| File | Purpose |
|------|---------|
| `repository/*Repository.java` | `IgnoreCase` in the search methods |
| `repository/UserRepository.java` | `@Query` for a case-insensitive login |
| `repository/ProductRepository.java` | also extends `JpaSpecificationExecutor<Product>` |
| `service/FieldFilterSpecification.java` | **new**: reusable filter conditions for text, equality, `IN`, ranges and `NULL` checks |
| `service/ProductService.java` | `find(...)` with filters and paging, `toggleProductStatus(id)` |
| `model/Product.java` | `boolean active` |
| `web/controller/*Controller.java` | search on categories and manufacturers. Every page returns `master-template` and sets `bodyContent`. |
| `templates/master-template.html` | **new**: the only template with `<html>`, `<head>`, the header and the footer |
| `templates/fragments/header.html` | **new**: the navigation bar |
| `templates/fragments/footer.html` | **new**: the footer |
| `templates/fragments/paging.html` | **new**: reusable pagination |
| `templates/*.html` | only the `<main>` with the content of the page |

> 💡 The `servlet/*.html` and `hello.html` templates stay as they are: the servlets from Exercises 1–3 render them directly, not through a controller.

---

## 2. Case-insensitive search – `IgnoreCase`

Exercise 6 left the search case-sensitive: *sneakers* didn't find *Sneakers 1*. Spring Data only needs one more keyword in the method name:

```java
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findAllByNameContainingIgnoreCase(String name);
}

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(String name, String description);
}

public interface ManufacturerRepository extends JpaRepository<Manufacturer, Long> {
    List<Manufacturer> findAllByNameContainingIgnoreCaseOrAddressContainingIgnoreCase(String name, String address);
}
```

| Part of the name | SQL |
|------------------|-----|
| `findAllBy` | `select … where` |
| `NameContaining` | `name like '%…%'` |
| `IgnoreCase` | `upper(name) like upper('%…%')` |
| `Or` | `or` |

`IgnoreCase` applies to **one** property, so with `Or` it is written after each of them. (`AllIgnoreCase` at the end applies it to all of them.)

The services already had `searchCategories` and `searchManufacturers` from Exercise 5, but no page used them. The two controllers now do the same as `ProductController`:

```java
@GetMapping
public String getCategoryPage(@RequestParam(required = false) String search, Model model) {
    List<Category> categories;
    if (search != null && !search.isBlank()) {
        categories = this.categoryService.searchCategories(search);
    } else {
        categories = this.categoryService.listCategories();
    }

    model.addAttribute("categories", categories);
    model.addAttribute("search", search);
    // ...
}
```

and `categories.html` and `manufacturers.html` get the same search form as `products.html`.

---

## 3. `@Query` – writing the query yourself

A method name is enough for simple queries, but it gets long, and some queries can't be expressed with it at all. `@Query` lets you write the query yourself. We use it for the login, so that `Darko.Sasanski` and `darko.sasanski` are the same user:

```java
public interface UserRepository extends JpaRepository<User, String> {
    Optional<User> findByUsernameAndPassword(String username, String password);

    // JPQL: works with the entity (User) and its fields, not with the table (users) and its columns
    @Query("select u from User u where lower(u.username) = lower(:username) and u.password = :password")
    Optional<User> findByUsernameIgnoreCaseAndPassword(@Param("username") String username,
                                                       @Param("password") String password);
}
```

```java
// AuthServiceImpl.login
return this.userRepository.findByUsernameIgnoreCaseAndPassword(username, password)
        .orElseThrow(InvalidUserCredentialsException::new);
```

- The query is **JPQL** (Jakarta Persistence Query Language), not SQL. It names the **entity** `User` and its field `username`, not the table `users`. Hibernate translates it to SQL for H2 or PostgreSQL.
- `:username` is a **named parameter**, filled from the argument with `@Param("username")`. Never glue user input into a query string: that's how SQL injection happens.
- With `@Query`, the method name is just a name: Spring Data doesn't parse it. We still keep it descriptive.
- The query is checked **at startup**, like method names. A typo (`from Users u`) stops the app with *… is not mapped*.
- Only the username is case-insensitive. The password stays case-sensitive.

> 💡 The session gets the `User` from the database, so the rest of the app (e.g. the shopping cart) sees `darko.sasanski` even when the user typed `Darko.Sasanski`.

| Way | Example | When |
|-----|---------|------|
| Query method | `findAllByNameContainingIgnoreCase` | simple conditions on a few fields |
| `@Query` (JPQL) | `select u from User u where lower(u.username) = …` | a query the name can't express, or a name that gets too long |
| `@Query(nativeQuery = true)` | real SQL | database-specific features. Avoid: it ties the code to one database. |
| Specification | `Specification.allOf(...)` | conditions that are combined **at runtime**, see §5 |

---

## 4. Master template – one layout for all pages

Every template had the same `<head>`, navigation bar, footer and `<script>`: about 60 lines, copied into 10 files. Changing a menu item meant changing 10 files.

Now there is **one** page with the layout, and the controller tells it which content to show:

```
master-template.html
├── <head> … Bootstrap …
├── fragments/header.html :: header      ← the navigation bar
├── ${bodyContent}                        ← "products", "categories", "login" …
├── fragments/footer.html :: footer
└── <script> … Bootstrap …
```

**`master-template.html`**
```html
<!DOCTYPE html>
<html lang="en" xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>WEB PROGRAMMING SHOP</title>
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.8/dist/css/bootstrap.min.css">
    <link rel="stylesheet" href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.13.1/font/bootstrap-icons.min.css">
</head>
<body>
<header th:replace="~{fragments/header :: header}"></header>

<!-- The controller puts the name of the page in "bodyContent", e.g. "products" -->
<main th:replace="~{${bodyContent}}"></main>

<footer th:replace="~{fragments/footer :: footer}"></footer>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.8/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
```

**`fragments/footer.html`**
```html
<footer th:fragment="footer" xmlns:th="http://www.thymeleaf.org"
        class="py-4 mt-5 border-top text-center text-body-secondary">
    WEB PROGRAMMING SHOP
</footer>
```

**`products.html`** – only the content is left:
```html
<main xmlns:th="http://www.thymeleaf.org" class="container my-4">
    <h1 class="mb-4">All products</h1>
    <!-- ... the filter form, the table, the button ... -->
</main>
```

**The controller** – every method that showed a page now returns `master-template`:
```java
// before
return "products";

// after
model.addAttribute("bodyContent", "products");
return "master-template";
```
`getHomePage`, `getLoginPage`, `getRegisterPage` and the two `add-form` methods had no `Model` parameter, so they got one. The `redirect:` returns don't change: a redirect doesn't render a template.

| Syntax | Meaning |
|--------|---------|
| `th:fragment="header"` | marks an element as a reusable fragment named `header` |
| `~{fragments/header :: header}` | the fragment `header` from the template `fragments/header.html` |
| `~{products}` | the **whole** template `products.html` |
| `~{${bodyContent}}` | the template whose name is in the model attribute `bodyContent` |
| `th:replace` | the element is **replaced** by the fragment |
| `th:insert` | the fragment is put **inside** the element |

> ⚠️ Write fragment expressions with `~{…}`. The old form without it (`th:replace="fragments/header"`, which last year's code used) is deprecated since Thymeleaf 3.1 and logs a warning.

### Which menu item is active?
Before, each page marked its own menu item with `active`. Now there is one header for all pages, so it decides from `bodyContent`:

```html
<a class="nav-link" th:href="@{/products}"
   th:classappend="${#strings.startsWith(bodyContent, 'product')} ? 'active'">Products</a>
```
`products` and `product-form` both start with `product`, so both pages mark *Products*.

> 💡 `${session.user}` in the header still works: a fragment sees the same model and session as the page that includes it.

---

## 5. Filtering with Specifications

The products page now filters by **name, category, manufacturer and level**, in any combination. With query methods we would need a method for every combination:

```java
findAllByNameContaining(name)
findAllByCategoryId(categoryId)
findAllByNameContainingAndCategoryId(name, categoryId)
findAllByNameContainingAndCategoryIdAndManufacturerIdAndLevel(...)   // 16 methods for 4 fields
```

A **Specification** is one condition of the `WHERE` clause, as an object. We build one for every filter that has a value and combine them at runtime.

### The repository
```java
// JpaSpecificationExecutor adds findAll(Specification), findAll(Specification, Pageable), count(Specification)...
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    List<Product> findAllByNameContainingIgnoreCase(String name);
}
```
`JpaSpecificationExecutor` is part of Spring Data JPA. As with `JpaRepository`, Spring Data provides the implementation.

### Reusable conditions – `FieldFilterSpecification`
The products page uses two of the methods:
```java
public class FieldFilterSpecification {

    // field LIKE '%value%', case-insensitive
    public static <T> Specification<T> filterContainsText(Class<T> clazz, String field, String value) {
        if (value == null || value.isBlank()) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.like(
                criteriaBuilder.lower(fieldToPath(field, root)),
                "%" + value.toLowerCase() + "%"
        );
    }

    // field = value, for ids, enums, booleans...
    public static <T, V> Specification<T> filterEquals(Class<T> clazz, String field, V value) {
        if (value == null) {
            return Specification.unrestricted();
        }

        return (root, query, criteriaBuilder) -> criteriaBuilder.equal(fieldToPath(field, root), value);
    }

    // "category.id" -> root.get("category").get("id")
    private static <T, X> Path<X> fieldToPath(String field, Root<T> root) { /* ... */ }

    // ... the other methods from the table below
}
```

The class also has methods the page doesn't use yet, ready for new filters. They all follow the same pattern:

| Method | SQL condition | Example |
|--------|---------------|---------|
| `filterContainsText(clazz, field, value)` | `lower(field) like '%value%'` | product name contains *sn* |
| `filterContainsTextInAny(clazz, value, fields...)` | `lower(f1) like '%value%' or lower(f2) like ...` | one search box over `"name"`, `"category.name"`, `"manufacturer.name"` |
| `filterStartsWith(clazz, field, value)` | `lower(field) like 'value%'` | names starting with *sn* |
| `filterEqualsIgnoreCase(clazz, field, value)` | `lower(field) = 'value'` | exact category name, any case |
| `filterEquals(clazz, field, value)` | `field = value` | `category.id`, `level`, `active` |
| `filterNotEquals(clazz, field, value)` | `field <> value` | every level except `DISCOUNT` |
| `filterIn(clazz, field, values)` | `field in (v1, v2, ...)` | several selected categories |
| `filterNotIn(clazz, field, values)` | `not (field in (v1, v2, ...))` | hide some categories |
| `greaterThanOrEqual(clazz, field, value)` | `field >= value` | minimum price |
| `lessThanOrEqual(clazz, field, value)` | `field <= value` | maximum price |
| `filterBetween(clazz, field, from, to)` | `field between from and to` | price range |
| `filterIsNull(clazz, field)` | `field is null` | products without a manufacturer |
| `filterIsNotNull(clazz, field)` | `field is not null` | products with a manufacturer |

- An empty value (`null`, a blank string, an empty list) gives `Specification.unrestricted()`, so the filter is simply skipped.
- `filterBetween` with only one bound works like `greaterThanOrEqual` or `lessThanOrEqual`, so a form where only *min* or only *max* is filled still works.
- `filterContainsTextInAny` joins its conditions with `or` (`criteriaBuilder.or(...)`). The methods themselves are combined with `and` in the service.

- A `Specification<T>` is a lambda `(root, query, criteriaBuilder) -> Predicate`: `root` is the entity (`Product`), `criteriaBuilder` builds the conditions (`like`, `equal`, `lower`, `greaterThan` …). This is the **Criteria API** of JPA.
- `fieldToPath` follows a path with dots, like `findByUserUsername…` in Exercise 6: `category.id` becomes `product.category_id` in SQL.
- An empty filter returns `Specification.unrestricted()`: a condition that adds **nothing** to the `WHERE`.

> ⚠️ Last year's code returned `null` for an empty filter. Since Spring Data JPA 4 (Spring Boot 4) `and(null)` and `where(null)` are not allowed any more. Use `Specification.unrestricted()`.

### The service
```java
@Override
public Page<Product> find(String name, Long categoryId, Long manufacturerId, ProductLevel level,
                          Integer pageNum, Integer pageSize) {
    // Every empty filter is "unrestricted", so it adds nothing to the WHERE clause
    Specification<Product> specification = Specification.allOf(
            filterContainsText(Product.class, "name", name),
            filterEquals(Product.class, "category.id", categoryId),
            filterEquals(Product.class, "manufacturer.id", manufacturerId),
            filterEquals(Product.class, "level", level)
    );

    return this.productRepository.findAll(specification, PageRequest.of(/* §6 */));
}
```
`Specification.allOf(...)` joins them with `and`. For `name=sn`, *Nike* and `DISCOUNT` the SQL log shows:
```sql
where lower(p1_0.name) like ? escape ''
  and p1_0.manufacturer_id=?
  and p1_0.level=?
```
With no filters at all there is no `where`: all products.

### The controller and the view
```java
@GetMapping
public String getProductPage(@RequestParam(required = false) String name,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) Long manufacturerId,
                             @RequestParam(required = false) ProductLevel level,
                             @RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "10") Integer pageSize,
                             Model model) {
    // No if/else: find() ignores the filters that are empty
    Page<Product> page = this.productService.find(name, categoryId, manufacturerId, level, pageNum - 1, pageSize);
    model.addAttribute("page", page);

    // The chosen filters, so the form shows them again
    model.addAttribute("name", name);
    model.addAttribute("categoryId", categoryId);
    model.addAttribute("manufacturerId", manufacturerId);
    model.addAttribute("level", level);

    // The options for the dropdowns
    model.addAttribute("categories", this.categoryService.listCategories());
    model.addAttribute("manufacturers", this.manufacturerService.listManufacturers());
    model.addAttribute("levels", ProductLevel.values());

    model.addAttribute("bodyContent", "products");
    return "master-template";
}
```

```html
<select class="form-select" id="filter-category" name="categoryId">
    <option value="">All categories</option>
    <option th:each="category : ${categories}"
            th:value="${category.id}"
            th:text="${category.name}"
            th:selected="${category.id == categoryId}"></option>
</select>
```
- *All categories* sends `categoryId=` (empty). Spring converts an empty value to `null` for `Long` and for the enum `ProductLevel`, so the filter is skipped.
- `th:selected` and `th:value="${name}"` keep the chosen filters in the form after the search.
- The ✕ button is just a link to `/products`, without parameters.

---

## 6. Pagination

`findAll` loads **every** row. With 3 products that's fine, with 100 000 it isn't. Pagination loads one page at a time.

| Type | What it is |
|------|------------|
| `Pageable` | the request: page number, page size, sort. `PageRequest.of(page, size, sort)` creates one. |
| `Page<T>` | the result: `getContent()` (the rows of this page), `getTotalElements()`, `getTotalPages()`, `getNumber()`, `isFirst()`, `hasNext()` … |

```java
return this.productRepository.findAll(
        specification,
        PageRequest.of(pageNum, pageSize, Sort.by(Sort.Direction.ASC, "name"))
);
```
For page 2 with 2 products per page Hibernate runs **two** queries: the page (`… order by p1_0.name offset ? rows fetch first ? rows only`, with 2 and 2) and the total (`select count(…)`).

> ⚠️ Spring Data counts pages **from 0**, users count from 1. The controller takes `pageNum` from 1 (`defaultValue = "1"`) and passes `pageNum - 1` to the service. Keep that conversion in one place, the controller, so the service works only with Spring's numbering.

> 💡 Always sort when you paginate. Without `order by` the database may return the rows in a different order for every query, and a product can show up on two pages, or on none.

### The view – `fragments/paging.html`
The table now loops over `page.content`, and below it comes a reusable fragment:

```html
<tr th:each="product : ${page.content}" class="product"> ... </tr>
...
<div th:replace="~{fragments/paging :: pageSection(${page})}"></div>
```

```html
<div th:fragment="pageSection(page)" ...>
    <nav th:if="${page.totalPages > 0}">
        <ul class="pagination mb-0">
            <li class="page-item" th:classappend="${page.first} ? 'disabled'">
                <a class="page-link" href="#" data-page-num="1">First</a>
            </li>
            <!-- Previous, up to 5 pages before and after the current one, Next, Last -->
        </ul>
    </nav>

    <select id="page-size" ...> 5, 10, 20, 50 </select>
    Total: <b th:text="${page.totalElements}"></b>

    <script>
        function updateQueryParameter(key, value) {
            const url = new URL(window.location.href);
            url.searchParams.set(key, value);
            window.location.href = url.toString();
        }
        // a click on a page link -> updateQueryParameter('pageNum', ...)
        // a new page size        -> pageSize=..., and back to pageNum=1
    </script>
</div>
```
- `th:fragment="pageSection(page)"` is a fragment **with a parameter**, like a method. Any page with a `Page` can use it.
- The links don't build the URL in Thymeleaf. A small script changes **only** `pageNum` (or `pageSize`) and keeps every other parameter, so the filters survive: `/products?name=sn&manufacturerId=2&pageNum=2&pageSize=5`. That's also why the fragment doesn't need to know which filters the page has.
- Submitting the filter form starts again from page 1, because the form doesn't send `pageNum`.

---

## 7. Soft delete – an active/inactive product

Deleting a product that is in someone's cart fails: the foreign key from `shopping_cart_products` protects it (see Exercise 6). And even when it works, the product disappears from the history. A **soft delete** keeps the row and only marks it:

```java
// Soft delete: an inactive product stays in the database, but can't be added to a cart.
// @ColumnDefault lets "update" add the column to a table that already has rows (prod).
@ColumnDefault("true")
private boolean active = true;
```

```java
@Override
public void toggleProductStatus(Long id) {
    Product product = findById(id);
    product.setActive(!product.isActive());
    this.productRepository.save(product);
}
```

```java
@PostMapping("/toggle-status/{id}")
public String toggleProductStatus(@PathVariable Long id) {
    this.productService.toggleProductStatus(id);
    return "redirect:/products";
}
```

```html
<span class="badge" th:classappend="${product.active} ? 'text-bg-success' : 'text-bg-secondary'"
      th:text="${product.active} ? 'ACTIVE' : 'INACTIVE'"></span>

<!-- Only an active product can be added to the cart -->
<form class="d-inline" th:if="${product.active}"
      th:action="@{/shopping-cart/add-product/{id}(id=${product.id})}" method="post"> ... </form>
```

- `= true` makes every new product active, also the ones created with the constructor in `DataHolder`.
- For a `boolean` field Lombok generates `isActive()` (not `getActive()`). Thymeleaf's `${product.active}` finds it either way.
- `@ColumnDefault("true")` is a Hibernate annotation. Without it, in `prod` `ddl-auto=update` tries `alter table product add column active boolean not null` on a table that already has products, and PostgreSQL refuses: the existing rows would have no value. With it the column is created as `active boolean default true not null`.
- **Delete** is still there for a hard delete. Choose per case: a typo can be deleted, a product that was ever sold should be deactivated.

---

## 8. Running & testing

1. Start the application (`dev`).
2. Log in as `Darko.Sasanski` / `ds` (mixed case). It works, and the header shows *Darko Sasanski*.
3. **Search:** `/categories?search=BOOK` finds *Books*. `/manufacturers?search=usa` finds *Nike* and *Amazon*.
4. **Layout:** open every page. They all have the same header and footer, and the active menu item follows the page (*Products* also on the add and edit forms).
5. **Filter:** on `/products`, choose *Nike* and *DISCOUNT*: only *Sneakers 3*. Type `2` in *Name*: only *Sneakers 2*. Watch the `where` in the SQL log change with every filter.
6. **Pagination:** open `/products?pageSize=2`. Page 1 has *Sneakers 1* and *2*, click *Next* for *Sneakers 3*. Change *Results per page* to 5: back to page 1 with all three.
7. Combine them: filter by *Nike*, then go to page 2 with `pageSize=2`. The filter stays in the URL.
8. **Soft delete:** deactivate *Sneakers 1*. It shows *INACTIVE* and has no *Add to cart*. Activate it again.
9. In the H2 console (`/h2`), `SELECT NAME, ACTIVE FROM PRODUCT` shows the status column.

---

## 9. Key concepts

1. **`IgnoreCase`** makes a query method case-insensitive, per property.
2. **`@Query`** holds a hand-written JPQL query. JPQL uses entities and fields, not tables and columns. Parameters are bound with `:name` and `@Param`.
3. **A Specification** is one `WHERE` condition as an object. `Specification.allOf(...)` combines them at runtime, and `unrestricted()` stands for "no condition".
4. **`JpaSpecificationExecutor`** gives a repository `findAll(Specification)` and `findAll(Specification, Pageable)`.
5. **Pagination:** a `Pageable` (`PageRequest.of`) asks for one page, a `Page` returns it with the totals. Pages are counted from 0.
6. **A master template** holds the layout once. Pages are fragments, chosen by the controller through `bodyContent`.
7. **Fragments** (`th:fragment`) are reusable pieces of HTML, and can take parameters like methods.
8. **Soft delete** marks a row as inactive instead of deleting it.

---

## 10. Common problems

| Symptom | Fix |
|---------|-----|
| *IllegalArgumentException: Other specification must not be null* | A filter returned `null`. Return `Specification.unrestricted()`. |
| The search is still case-sensitive | `IgnoreCase` is missing after one of the properties. |
| *… is not mapped* at startup | The `@Query` uses the table name (`users`) instead of the entity (`User`). |
| *No parameter binding found for name …* | `@Param("…")` doesn't match the `:name` in the query. |
| The page shows the header twice | The content template still has its own `<header>`. Keep only the `<main>`. |
| *Error resolving template [${bodyContent}]* or an empty page | The controller didn't set `bodyContent`, or it has a typo. |
| A warning about deprecated fragment expressions in the log | Write `~{fragments/header :: header}`, not `fragments/header :: header`. |
| *Page index must not be less than zero* | `pageNum=0` or `pageNum - 1` is done twice. Pages in the URL start from 1. |
| The same product on two pages | The query has no sort. Use `PageRequest.of(page, size, Sort.by(...))`. |
| The filters are lost when changing the page | The page links build their own URL. Change only `pageNum` and keep the other parameters. |
| *Failed to convert value of type 'java.lang.String' to required type 'ProductLevel'* | The level isn't one of `DISCOUNT, NORMAL, SILVER, GOLD`, e.g. `level=discount`. Enum names are case-sensitive. |
| In `prod`: *column "active" … contains null values* | `@ColumnDefault("true")` is missing on `active`. |

---

## 11. Try it yourself

1. **Only active products for customers:** add a fifth filter, `filterEquals(Product.class, "active", true)`, and a checkbox *Show inactive* that removes it.
2. **Protect the cart:** hiding the button isn't enough, a POST to `/shopping-cart/add-product/{id}` still works. Throw a new `ProductNotActiveException` in `addProductToShoppingCart` for an inactive product.
3. **Price range:** add `minPrice` and `maxPrice` inputs to the filter form and use `filterBetween(Product.class, "price", minPrice, maxPrice)` in the service. Try it with only one of the two filled.
4. **Sorting from the page:** add a `sort` parameter (`name`, `price`) and a direction, and use them in `PageRequest.of`. Keep the page links working.
5. **Paginate categories:** use `findAll(Pageable)` from `JpaRepository` and the **same** `paging.html` fragment.
6. **Your own JPQL:** write `@Query("select p from Product p where p.category.name = :categoryName")` and count the products per category with `select p.category.name, count(p) from Product p group by p.category.name`.
7. **A title per page:** add a `title` model attribute and use it in `<title>` of the master template.
8. **One search box:** replace the name filter with `filterContainsTextInAny(Product.class, text, "name", "category.name", "manufacturer.name")` and check the `or` in the SQL log.
9. **Several categories at once:** change the category `<select>` to `multiple`, receive `@RequestParam(required = false) List<Long> categoryIds` and use `filterIn(Product.class, "category.id", categoryIds)`.
