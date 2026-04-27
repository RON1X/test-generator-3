---
name: selenide-page-object
description: Стиль написания Page Object в проекте CODA — как объявлять локаторы, структурировать методы, использовать @Step, возвращать this. Применяй при любой генерации/редактировании Page Object классов.
---

# Selenide Page Object Style (CODA)

Эталонный стиль Page Object для проекта автотестов CODA.

## Структура класса

```java
package pages;

import com.codeborne.selenide.SelenideElement;
import io.qameta.allure.Step;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$x;
import static com.codeborne.selenide.Selenide.open;

public class AuthorizationPage {

    private final SelenideElement
        usernameInput = $("#username"),
        passwordInput = $("#password"),
        loginButton = $("#login"),
        profileName = $(".profile-name");

    @Step("Открыть страницу: {url}")
    public AuthorizationPage openPage(String url) {
        open(url);
        return this;
    }

    @Step("Ввести username: '{username}'")
    public AuthorizationPage setUsername(String username) {
        usernameInput.setValue(username);
        return this;
    }

    @Step("Ввести пароль")
    public AuthorizationPage setPassword(String password) {
        passwordInput.setValue(password);
        return this;
    }

    @Step("Нажать кнопку «Продолжить»")
    public AuthorizationPage clickLogin() {
        loginButton.click();
        return this;
    }

    @Step("Проверить успешную авторизацию (ФИО: {fio})")
    public AuthorizationPage checkSuccessfulAuthorization(String fio) {
        profileName.shouldBe(visible).shouldHave(text(fio));
        return this;
    }
}
```

## Правила

### Локаторы

- Все `SelenideElement` — в **одном блоке** через запятую:
  ```java
  private final SelenideElement
      usernameInput = $("#username"),
      passwordInput = $("#password");
  ```
- **Не** оборачивай в `By.cssSelector(...)` — пиши `$("...")` напрямую.
- Для XPath используй `$x("//...")`.
- Имена — camelCase с суффиксом типа: `*Input`, `*Button`, `*Link`, `*Checkbox`, `*Select`, `*Dropdown`, `*Notification`, `*Label`.

### Методы

- **Каждый** метод возвращает `this` (fluent API), кроме `void`-методов проверки внутри других методов.
- Имена методов — глаголы в camelCase:
  - Действия: `open`, `click`, `set`, `select`, `check` → `openPage`, `clickLogin`, `setUsername`, `selectStrategy`
  - Проверки: `check` → `checkSuccessfulAuthorization`, `checkErrorMessage`, `checkRequiredFieldError`
- Никаких `get*` методов, возвращающих значения — проверки делаем внутри Page Object, не вытаскиваем данные наружу.

### Аннотации

- `@Step("...")` — **на каждом** публичном методе.
- Текст `@Step` — на **русском**, с placeholder'ами `{param}`:
  - ✅ `@Step("Ввести username: '{username}'")`
  - ✅ `@Step("Нажать кнопку «Сохранить»")`
  - ❌ `@Step("Click save button")` — английский недопустим
- Для чувствительных параметров (пароль) не включай значение в `@Step`:
  - ✅ `@Step("Ввести пароль")`

### Проверки (assertions)

Проверки **внутри** Page Object через Selenide-condition'ы:

```java
element.shouldBe(visible);
element.shouldHave(text("Текст"));
element.shouldHave(exactText("Точный текст"));
element.shouldHave(value("abc"));
element.shouldNotBe(visible);
```

Не тащи AssertJ в Page Object — только Selenide conditions. AssertJ используется только если абсолютно необходимо сравнивать сложные структуры данных (в таком случае — в тестовом классе, не в Page Object).

### Импорты

Статические импорты обязательны:
```java
import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$x;
import static com.codeborne.selenide.Selenide.open;
```

### Чего не делать

- ❌ Не создавай конструкторы с параметрами WebDriver — Selenide рулит драйвером сам.
- ❌ Не используй `PageFactory` / `@FindBy` — это чистый Selenide, не Selenium.
- ❌ Не инициализируй локаторы в конструкторе — только в полях.
- ❌ Не возвращай `SelenideElement` или `String` из публичных методов — возвращай `this`.
- ❌ Не смешивай действия и проверки в одном методе (если это не логически одна операция).
- ❌ Не делай `Thread.sleep` — используй Selenide waits (`$(...).shouldBe(visible)`).

## Переход на следующую страницу

Если действие ведёт на другую страницу, метод возвращает её Page Object:

```java
@Step("Нажать кнопку «Продолжить»")
public DashboardPage clickLoginToDashboard() {
    loginButton.click();
    return new DashboardPage();
}
```

Решение о том, возвращать ли `this` или новую страницу — по логике навигации. Если в проекте принято всё возвращать `this` и переходы делать через `new DashboardPage()` снаружи — следуй этому.
