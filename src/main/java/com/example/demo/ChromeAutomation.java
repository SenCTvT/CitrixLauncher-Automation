package com.example.demo;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.WaitForSelectorState;

import java.io.InputStream;
import java.util.List;
import java.util.Properties;

public class ChromeAutomation {

    public static void main(String[] args) {

        Properties props = loadProperties();
        String url = props.getProperty("citrix.url", "https://elworkspace.cloud.com/Citrix/StoreWeb/#/home");
        String email = props.getProperty("citrix.email");
        String username = props.getProperty("citrix.username");
        String password = props.getProperty("citrix.password");

        if (password == null || password.isBlank()) {
            throw new IllegalStateException("citrix.password is missing in application.properties");
        }

        try (Playwright playwright = Playwright.create()) {

            Browser browser = playwright.chromium().launch(
                    new BrowserType.LaunchOptions()
                            .setChannel("chrome")
                            .setHeadless(false)
                            .setSlowMo(300)
                            .setIgnoreDefaultArgs(List.of("--enable-automation"))
            );

            BrowserContext context = browser.newContext();
            Page page = context.newPage();

            // STEP 1: Open Citrix
            page.navigate(url);

            // STEP 2: Microsoft email authentication
            page.getByRole(
                    AriaRole.TEXTBOX,
                    new Page.GetByRoleOptions().setName("Enter your email, phone, or")
            ).fill(email);

            page.getByRole(
                    AriaRole.BUTTON,
                    new Page.GetByRoleOptions().setName("Next")
            ).click();

            // STEP 3: Username authentication
            page.getByRole(
                    AriaRole.TEXTBOX,
                    new Page.GetByRoleOptions().setName("User Name")
            ).fill(username);

            page.getByText(
                    "Continue",
                    new Page.GetByTextOptions().setExact(true)
            ).click();

            // STEP 4: Password authentication
            Locator passwordBox = page.getByRole(
                    AriaRole.TEXTBOX,
                    new Page.GetByRoleOptions().setName("Password")
            );
            passwordBox.fill(password);

            Locator signOnBtn = page.locator(
                    "button:has-text('Sign On'), a:has-text('Sign On'), input[value='Sign On']"
            ).first();

            if (signOnBtn.isVisible()) {
                signOnBtn.click();
            } else {
                passwordBox.press("Enter");
            }

            // STEP 5: Wait for Mobile MFA completion until the Desktop tile renders
            System.out.println("Waiting for mobile MFA approval and Citrix StoreWeb dashboard...");
            Locator desktopTile = page.getByText("Accenture Windows 11 Desktops Prod", new Page.GetByTextOptions().setExact(false)).first();
            desktopTile.waitFor(new Locator.WaitForOptions()
                    .setState(WaitForSelectorState.VISIBLE)
                    .setTimeout(120_000));

            // STEP 6: Click the Accenture Windows 11 Desktops Prod tile
            System.out.println("Clicking Accenture Windows 11 Desktops Prod...");
            desktopTile.click();

            // STEP 7: Wait 5 minutes (300,000 ms) before ending the automation
            System.out.println("Desktop launched. Waiting 5 minutes before closing...");
            page.waitForTimeout(300_000);

            System.out.println("Closing automation...");
            browser.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream input = ChromeAutomation.class.getResourceAsStream("/application.properties")) {
            if (input == null) {
                throw new IllegalStateException("application.properties not found in src/main/resources/");
            }
            props.load(input);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load application.properties", e);
        }
        return props;
    }
}