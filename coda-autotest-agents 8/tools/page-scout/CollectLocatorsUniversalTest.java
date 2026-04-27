package support.locators;

import com.codeborne.selenide.Selenide;
import org.junit.jupiter.api.Test;
// Замени импорты под реальную структуру своего проекта:
// import support.TestBase;
// import support.annotations.WithLogin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Универсальный сборщик локаторов для любой страницы веб-админки.
 *
 * Использует существующие PageElementCollector и LocatorsExporter из проекта.
 *
 * <p><b>Параметры (system properties):</b></p>
 * <ul>
 *   <li>{@code -Dcollect.url} — URL страницы (обязательный)</li>
 *   <li>{@code -Dcollect.withLogin} — true/false, авторизоваться ли перед открытием (default: true)</li>
 *   <li>{@code -Dcollect.outputDir} — куда сохранить locators.json (default: target/locators)</li>
 * </ul>
 *
 * <p><b>Пример запуска:</b></p>
 * <pre>
 * # С авторизацией
 * mvn test -Dtest=CollectLocatorsUniversalTest#collectWithLogin \
 *     -Dcollect.url=https://coda-ift.sigma.sbrf.ru/experiments \
 *     -Dcollect.outputDir=.claude/history/22.04.2026_14-30_locators-experiments
 *
 * # Без авторизации (страница логина и т.п.)
 * mvn test -Dtest=CollectLocatorsUniversalTest#collectNoLogin \
 *     -Dcollect.url=https://coda-ift.sigma.sbrf.ru/login \
 *     -Dcollect.outputDir=.claude/history/22.04.2026_14-30_locators-login
 * </pre>
 *
 * <p>После запуска в {@code outputDir} появятся:</p>
 * <ul>
 *   <li>{@code locators.json} — полные данные всех элементов</li>
 *   <li>{@code locators_raw.md} — сырой Markdown-отчёт от LocatorsExporter</li>
 * </ul>
 *
 * <p>Мульти-агентная система далее анализирует {@code locators.json} и генерирует
 * семантический {@code locators.md} с приоритизацией.</p>
 */
public class CollectLocatorsUniversalTest extends TestBase {

    /**
     * Вариант сбора с предварительной авторизацией.
     * Используется для любых страниц за логином.
     */
    @Test
    @WithLogin
    void collectWithLogin() {
        doCollect();
    }

    /**
     * Вариант сбора без авторизации.
     * Используется для публичных страниц (логин, восстановление пароля и т.п.).
     */
    @Test
    void collectNoLogin() {
        doCollect();
    }

    private void doCollect() {
        String url = System.getProperty("collect.url");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException(
                "Не задан -Dcollect.url. Пример:\n" +
                "  mvn test -Dtest=CollectLocatorsUniversalTest#collectWithLogin " +
                "-Dcollect.url=https://coda-ift.sigma.sbrf.ru/experiments"
            );
        }

        String outputDir = System.getProperty("collect.outputDir", "target/locators");
        Path outDir = Paths.get(outputDir);

        try {
            Files.createDirectories(outDir);
        } catch (Exception e) {
            throw new RuntimeException("Не удалось создать output директорию: " + outDir, e);
        }

        System.out.println("[LOCATORS] Opening: " + url);
        Selenide.open(url);

        PageElementCollector collector = new PageElementCollector();
        PageLocators locators = collector.collect(url);

        LocatorsExporter exporter = new LocatorsExporter();
        exporter.exportJson(locators, outDir.resolve("locators.json"));
        exporter.exportMarkdown(locators, outDir.resolve("locators_raw.md"));

        System.out.println("[LOCATORS] Saved to: " + outDir.toAbsolutePath());
        System.out.println("[LOCATORS] Elements collected: " +
            "inputs=" + (locators.getInputs() != null ? locators.getInputs().size() : 0) +
            ", buttons=" + (locators.getButtons() != null ? locators.getButtons().size() : 0) +
            ", links=" + (locators.getLinks() != null ? locators.getLinks().size() : 0));
    }
}
