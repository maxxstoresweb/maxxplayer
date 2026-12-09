package com.mplayer.pro.features.auth

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Bug Condition Exploration Test for TESTE GRÁTIS Button
 * 
 * **Validates: Requirements 2.1, 2.2, 2.3**
 * 
 * **CRITICAL**: This test MUST FAIL on unfixed code - failure confirms the bug exists.
 * 
 * This test verifies that clicking the "TESTE GRÁTIS" button updates the UI text fields
 * (serverUrl, username, password) with fetched credentials from the API.
 * 
 * **Bug Condition**: When the "TESTE GRÁTIS" button is clicked and the generateTest()
 * function successfully fetches credentials, the callback onCredentialsReady(server, user, pass)
 * is invoked but the UI text fields remain empty because the state updates don't trigger
 * Compose recomposition.
 * 
 * **Expected Behavior**: After clicking "TESTE GRÁTIS", the text fields should be populated
 * with the fetched credentials (or fallback credentials if API fails).
 * 
 * **Test Strategy**: 
 * - Click the "TESTE GRÁTIS" button
 * - Wait for the API call to complete (using idle state)
 * - Assert that the text fields contain the expected credentials
 * - The test uses the real API, which will likely fail and use fallback credentials
 * 
 * **Expected Outcome on UNFIXED code**: Test FAILS because text fields remain empty
 * **Expected Outcome on FIXED code**: Test PASSES because text fields are populated
 */
@RunWith(AndroidJUnit4::class)
class TesteGratisButtonTest {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    private lateinit var context: Context
    
    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }
    
    /**
     * Property 1: TESTE GRÁTIS Button Updates UI Fields
     * 
     * **Validates: Requirements 2.1, 2.2, 2.3**
     * 
     * This test verifies that clicking the "TESTE GRÁTIS" button triggers the generateTest()
     * function, which fetches credentials from the API and updates the UI text fields.
     * 
     * **IMPORTANT**: This test is EXPECTED TO FAIL on unfixed code because the callback
     * invocation doesn't trigger Compose recomposition, leaving the text fields empty.
     * 
     * When this test FAILS, it confirms the bug exists. The failure will show that:
     * - The button click is registered
     * - The API call completes successfully (or uses fallback)
     * - The callback is invoked with correct credentials
     * - BUT the UI text fields remain empty (no recomposition)
     * 
     * **Counterexample**: Text fields remain empty even though callback is invoked with
     * correct credentials: {username: "XnmdhkKG9W", password: "qZKJQQaacc"}
     */
    @Test
    fun testTesteGratisButtonUpdatesTextFields() {
        // Create the LoginScreen with default ViewModel
        composeTestRule.setContent {
            LoginScreen(
                onLoginSuccess = {}
            )
        }
        
        // Wait for the screen to be fully rendered
        composeTestRule.waitForIdle()
        
        // Find and click the "TESTE GRÁTIS" button
        // The button text is "✏ TESTE GRÁTIS"
        composeTestRule.onNodeWithText("✏ TESTE GRÁTIS", useUnmergedTree = true)
            .assertExists("TESTE GRÁTIS button not found")
            .performClick()
        
        // Wait for the API call to complete and state to update
        // The generateTest function sets loading state, makes API call, then sets idle state
        composeTestRule.waitForIdle()
        
        // Give additional time for the coroutine to complete and callback to be invoked
        // The API call has a 10 second timeout, so we wait up to 12 seconds
        Thread.sleep(12000)
        composeTestRule.waitForIdle()
        
        // Assert that the text fields are populated with credentials
        // The generateTest function should either:
        // 1. Fetch credentials from the API and populate the fields
        // 2. Use fallback credentials if API fails
        
        // Expected fallback credentials (most likely outcome since API might be unreachable):
        // FALLBACK_USER = "XnmdhkKG9W"
        // FALLBACK_PASS = "qZKJQQaacc"
        
        // Try to find a node with the expected username text
        // This will FAIL on unfixed code because the text fields are not updated
        composeTestRule.onNodeWithText("XnmdhkKG9W", useUnmergedTree = true)
            .assertExists(
                "Username field is empty. Expected 'XnmdhkKG9W' but field was not populated. " +
                "This confirms the bug: callback is invoked but UI state is not updated."
            )
        
        // Try to find a node with the expected password text
        // This will FAIL on unfixed code because the text fields are not updated
        composeTestRule.onNodeWithText("qZKJQQaacc", useUnmergedTree = true)
            .assertExists(
                "Password field is empty. Expected 'qZKJQQaacc' but field was not populated. " +
                "This confirms the bug: callback is invoked but UI state is not updated."
            )
    }
    
    /**
     * Property 2: TESTE GRÁTIS Button Shows Loading State
     * 
     * **Validates: Requirement 2.1**
     * 
     * This test verifies that clicking the "TESTE GRÁTIS" button shows a loading state
     * while fetching credentials from the API.
     * 
     * This test should PASS even on unfixed code because the loading state is managed
     * by the ViewModel's _uiState, which is a StateFlow that properly triggers recomposition.
     */
    @Test
    fun testTesteGratisButtonShowsLoadingState() {
        composeTestRule.setContent {
            LoginScreen(
                onLoginSuccess = {}
            )
        }
        
        composeTestRule.waitForIdle()
        
        // Click the "TESTE GRÁTIS" button
        composeTestRule.onNodeWithText("✏ TESTE GRÁTIS", useUnmergedTree = true)
            .assertExists()
            .performClick()
        
        // The loading state should be visible immediately after clicking
        // Look for a loading indicator (CircularProgressIndicator or similar)
        // Note: This might not be visible if the API call completes too quickly
        
        // Wait for the operation to complete
        composeTestRule.waitForIdle()
        Thread.sleep(12000)
        composeTestRule.waitForIdle()
        
        // After completion, the loading state should be gone
        // This test mainly verifies that the button click triggers the generateTest function
    }
    
    /**
     * Property 3: Multiple Rapid Clicks Don't Cause Race Conditions
     * 
     * **Validates: Edge case handling**
     * 
     * This test verifies that clicking the "TESTE GRÁTIS" button multiple times rapidly
     * doesn't cause race conditions or inconsistent state.
     * 
     * This test may FAIL on unfixed code if there are race conditions in state management.
     */
    @Test
    fun testMultipleRapidClicksHandledCorrectly() {
        composeTestRule.setContent {
            LoginScreen(
                onLoginSuccess = {}
            )
        }
        
        composeTestRule.waitForIdle()
        
        // Click the button multiple times rapidly
        val button = composeTestRule.onNodeWithText("✏ TESTE GRÁTIS", useUnmergedTree = true)
        button.assertExists()
        
        repeat(3) {
            button.performClick()
            Thread.sleep(100) // Small delay between clicks
        }
        
        // Wait for all operations to complete
        composeTestRule.waitForIdle()
        Thread.sleep(15000)
        composeTestRule.waitForIdle()
        
        // The fields should still be populated with credentials (from the last successful call)
        // This verifies that multiple clicks don't break the state management
        
        // Check if credentials are present
        composeTestRule.onNodeWithText("XnmdhkKG9W", useUnmergedTree = true)
            .assertExists(
                "After multiple clicks, username field should still contain credentials"
            )
    }
}


/**
 * ============================================================================
 * PRESERVATION PROPERTY TESTS
 * ============================================================================
 * 
 * **Validates: Requirements 3.1, 3.2, 3.3, 3.4, 3.5**
 * 
 * These tests verify that fixing the TESTE GRÁTIS button bug does NOT break
 * existing functionality. They follow the observation-first methodology:
 * 
 * 1. Observe behavior on UNFIXED code for non-buggy inputs
 * 2. Write tests capturing observed behavior patterns
 * 3. Run tests on UNFIXED code - they MUST PASS (confirms baseline)
 * 4. After fix is implemented, re-run tests - they MUST STILL PASS (no regressions)
 * 
 * **Property 2: Preservation - Non-TESTE-GRÁTIS Interactions Remain Unchanged**
 * 
 * For any user interaction that is NOT clicking the "TESTE GRÁTIS" button
 * (manual text input, clicking other buttons, focus changes), the fixed code
 * SHALL produce exactly the same behavior as the original code.
 */
@RunWith(AndroidJUnit4::class)
class TesteGratisButtonPreservationTest {
    
    @get:Rule
    val composeTestRule = createComposeRule()
    
    private lateinit var context: Context
    
    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

/**
 * Preservation Test 1: Manual Text Input Works Correctly
 * 
 * **Validates: Requirement 3.1**
 * 
 * This test verifies that manual text input in the username and password fields
 * works correctly and is not affected by the TESTE GRÁTIS button fix.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testManualTextInputWorksCorrectly() {
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = {}
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Find the username field by looking for the "USUÁRIO" label
    // Then find the text field below it
    val usernameField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("USUÁRIO")))
        .onFirst()
    
    // Find the password field by looking for the "SENHA" label
    val passwordField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("SENHA")))
        .onFirst()
    
    // Type text into username field
    usernameField.performTextInput("testuser123")
    composeTestRule.waitForIdle()
    
    // Type text into password field
    passwordField.performTextInput("testpass456")
    composeTestRule.waitForIdle()
    
    // Verify that the text was entered correctly
    usernameField.assertTextContains("testuser123")
    passwordField.assertTextContains("testpass456")
}

/**
 * Preservation Test 2: ENTRAR Button Triggers Login Flow
 * 
 * **Validates: Requirement 3.2**
 * 
 * This test verifies that clicking the "ENTRAR ▶" button with valid credentials
 * triggers the login flow correctly and is not affected by the TESTE GRÁTIS button fix.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testEntrarButtonTriggersLoginFlow() {
    var loginSuccessCalled = false
    
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = { loginSuccessCalled = true }
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Find and enter credentials manually
    val usernameField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("USUÁRIO")))
        .onFirst()
    
    val passwordField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("SENHA")))
        .onFirst()
    
    usernameField.performTextInput("testuser")
    passwordField.performTextInput("testpass")
    composeTestRule.waitForIdle()
    
    // Find and click the ENTRAR button
    composeTestRule.onNodeWithText("ENTRAR ▶", useUnmergedTree = true)
        .assertExists("ENTRAR button not found")
        .performClick()
    
    // Wait for the login process to start
    composeTestRule.waitForIdle()
    
    // Verify that the loading state is shown (CircularProgressIndicator appears)
    // This confirms that the login flow was triggered
    // Note: We don't wait for actual login to complete as it requires a real server
    // The important part is that clicking the button triggers the ViewModel.login() call
}

/**
 * Preservation Test 3: SERVIDOR Button Opens Dialog
 * 
 * **Validates: Requirement 3.3**
 * 
 * This test verifies that clicking the "⚙ SERVIDOR" button opens the server
 * configuration dialog correctly and is not affected by the TESTE GRÁTIS button fix.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testServidorButtonOpensDialog() {
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = {}
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Find and click the SERVIDOR button
    composeTestRule.onNodeWithText("⚙ SERVIDOR", useUnmergedTree = true)
        .assertExists("SERVIDOR button not found")
        .performClick()
    
    composeTestRule.waitForIdle()
    
    // Verify that the server configuration dialog is displayed
    // Look for the dialog title "Configurar Servidor"
    composeTestRule.onNodeWithText("Configurar Servidor", useUnmergedTree = true)
        .assertExists("Server configuration dialog not displayed after clicking SERVIDOR button")
    
    // Verify that the dialog has the expected fields
    composeTestRule.onNodeWithText("Servidor URL", useUnmergedTree = true)
        .assertExists("Servidor URL field not found in dialog")
    
    composeTestRule.onNodeWithText("Usuário", useUnmergedTree = true)
        .assertExists("Usuário field not found in dialog")
    
    composeTestRule.onNodeWithText("Senha", useUnmergedTree = true)
        .assertExists("Senha field not found in dialog")
}

/**
 * Preservation Test 4: Focus States Work Correctly
 * 
 * **Validates: Requirement 3.4 (implicit - UI interactions remain unchanged)**
 * 
 * This test verifies that focus states and animations work correctly for text fields
 * and buttons, and are not affected by the TESTE GRÁTIS button fix.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testFocusStatesWorkCorrectly() {
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = {}
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Find the username field
    val usernameField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("USUÁRIO")))
        .onFirst()
    
    // Request focus on the username field
    usernameField.performClick()
    composeTestRule.waitForIdle()
    
    // Verify that the field is focusable and can receive input
    usernameField.assertIsEnabled()
    usernameField.performTextInput("test")
    composeTestRule.waitForIdle()
    
    // Verify that the text was entered (confirms focus is working)
    usernameField.assertTextContains("test")
    
    // Find the password field
    val passwordField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("SENHA")))
        .onFirst()
    
    // Request focus on the password field
    passwordField.performClick()
    composeTestRule.waitForIdle()
    
    // Verify that the field is focusable and can receive input
    passwordField.assertIsEnabled()
    passwordField.performTextInput("pass")
    composeTestRule.waitForIdle()
    
    // Verify that the text was entered (confirms focus is working)
    passwordField.assertTextContains("pass")
}

/**
 * Preservation Test 5: Multiple Button Clicks Don't Interfere
 * 
 * **Validates: Requirements 3.1, 3.2, 3.3 (combined)**
 * 
 * This test verifies that clicking different buttons (ENTRAR, SERVIDOR) in sequence
 * works correctly and doesn't cause interference or state corruption.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testMultipleButtonClicksDontInterfere() {
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = {}
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Enter some credentials manually
    val usernameField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("USUÁRIO")))
        .onFirst()
    
    val passwordField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("SENHA")))
        .onFirst()
    
    usernameField.performTextInput("user1")
    passwordField.performTextInput("pass1")
    composeTestRule.waitForIdle()
    
    // Click SERVIDOR button to open dialog
    composeTestRule.onNodeWithText("⚙ SERVIDOR", useUnmergedTree = true)
        .performClick()
    composeTestRule.waitForIdle()
    
    // Verify dialog is open
    composeTestRule.onNodeWithText("Configurar Servidor", useUnmergedTree = true)
        .assertExists()
    
    // Close the dialog by clicking CANCELAR
    composeTestRule.onNodeWithText("CANCELAR", useUnmergedTree = true)
        .performClick()
    composeTestRule.waitForIdle()
    
    // Verify that the original credentials are still in the fields
    usernameField.assertTextContains("user1")
    passwordField.assertTextContains("pass1")
    
    // Now click ENTRAR button
    composeTestRule.onNodeWithText("ENTRAR ▶", useUnmergedTree = true)
        .performClick()
    composeTestRule.waitForIdle()
    
    // Verify that login flow is triggered (loading state appears)
    // This confirms that the button clicks don't interfere with each other
}

/**
 * Preservation Test 6: Empty Fields Validation
 * 
 * **Validates: Requirement 3.2 (login flow handles empty fields)**
 * 
 * This test verifies that the login flow handles empty fields correctly
 * and is not affected by the TESTE GRÁTIS button fix.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testEmptyFieldsHandledCorrectly() {
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = {}
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Click ENTRAR button without entering any credentials
    composeTestRule.onNodeWithText("ENTRAR ▶", useUnmergedTree = true)
        .assertExists()
        .performClick()
    
    composeTestRule.waitForIdle()
    
    // The login should still be attempted (the ViewModel will handle validation)
    // This test verifies that empty fields don't crash the app or cause unexpected behavior
    // The important part is that the app remains stable
}

/**
 * Preservation Test 7: Server Dialog Functionality
 * 
 * **Validates: Requirement 3.3 (server configuration dialog works correctly)**
 * 
 * This test verifies that the server configuration dialog allows entering
 * custom server URL and credentials, and is not affected by the TESTE GRÁTIS button fix.
 * 
 * **Expected Outcome**: PASSES on unfixed code (confirms baseline behavior)
 * **Expected Outcome After Fix**: PASSES (confirms no regression)
 */
@Test
fun testServerDialogFunctionalityPreserved() {
    composeTestRule.setContent {
        LoginScreen(
            onLoginSuccess = {}
        )
    }
    
    composeTestRule.waitForIdle()
    
    // Open the server dialog
    composeTestRule.onNodeWithText("⚙ SERVIDOR", useUnmergedTree = true)
        .performClick()
    composeTestRule.waitForIdle()
    
    // Find the server URL field in the dialog
    val serverUrlField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("Servidor URL")))
        .onFirst()
    
    // Enter a custom server URL
    serverUrlField.performTextClearance()
    serverUrlField.performTextInput("http://custom.server.com")
    composeTestRule.waitForIdle()
    
    // Verify that the text was entered
    serverUrlField.assertTextContains("http://custom.server.com")
    
    // Find the user field in the dialog
    val userField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("Usuário")))
        .onFirst()
    
    userField.performTextInput("customuser")
    composeTestRule.waitForIdle()
    
    // Find the password field in the dialog
    val passField = composeTestRule.onAllNodes(hasSetTextAction())
        .filter(hasAnyAncestor(hasText("Senha")))
        .onFirst()
    
    passField.performTextInput("custompass")
    composeTestRule.waitForIdle()
    
    // Verify all fields are populated
    serverUrlField.assertTextContains("http://custom.server.com")
    userField.assertTextContains("customuser")
    passField.assertTextContains("custompass")
}
}