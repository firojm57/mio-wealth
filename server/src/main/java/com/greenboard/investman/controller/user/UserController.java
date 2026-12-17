package com.greenboard.investman.controller.user;

import com.greenboard.investman.security.SessionCookie;
import com.greenboard.investman.service.user.AccountDataService;
import com.greenboard.investman.service.user.UserProfileService;
import com.greenboard.investman.vo.user.AccountExportVO;
import com.greenboard.investman.vo.user.DeleteAccountRequestVO;
import com.greenboard.investman.vo.user.UserProfileUpdateVO;
import com.greenboard.investman.vo.user.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "5. User Profile", description = "Tenant investor profile and personal information")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserProfileService userProfileService;
    private final AccountDataService accountDataService;
    private final SessionCookie sessionCookie;

    public UserController(UserProfileService userProfileService, AccountDataService accountDataService, SessionCookie sessionCookie) {
        this.userProfileService = userProfileService;
        this.accountDataService = accountDataService;
        this.sessionCookie = sessionCookie;
    }

    @GetMapping("/profile")
    @Operation(summary = "Get Current User Profile", description = "Retrieves personal profile details for the authenticated user from their isolated tenant schema.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User profile retrieved successfully"),
            @ApiResponse(responseCode = "204", description = "Nobody is signed in (the app asks this on start)"),
            @ApiResponse(responseCode = "404", description = "Profile not found")
    })
    public ResponseEntity<UserProfileVO> getCurrentUserProfile(Principal principal) {
        if (principal == null) {
            return ResponseEntity.noContent().build();
        }
        log.info("Fetching profile for user '{}'", principal.getName());
        UserProfileVO profile = userProfileService.getUserProfileByUserId(principal.getName());
        if (profile == null) {
            log.warn("Profile not found for user '{}'", principal.getName());
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(profile);
    }

    @PutMapping("/profile")
    @Operation(summary = "Correct profile details", description = "Saves name, e-mail and mobile. The e-mail is also the password-reset address and must not belong to another account.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Saved; the updated profile"),
            @ApiResponse(responseCode = "400", description = "A field breaks a rule"),
            @ApiResponse(responseCode = "409", description = "Another account uses that e-mail")
    })
    public UserProfileVO updateProfile(@Valid @RequestBody UserProfileUpdateVO update, Principal principal) {
        return userProfileService.updateProfile(principal.getName(), update);
    }

    @GetMapping("/me/export")
    @Operation(summary = "Download all my data", description = "One JSON file with the profile and every investment, saving, debt, cash-flow entry and category, in the API's own formats.")
    @ApiResponse(responseCode = "200", description = "The file, as an attachment")
    public ResponseEntity<AccountExportVO> export(Principal principal) {
        String fileName = "mio-wealth-" + principal.getName() + "-" + LocalDate.now() + ".json";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .body(accountDataService.export(principal.getName()));
    }

    @PostMapping("/me/delete")
    @Operation(summary = "Delete my account", description = "After the password is typed again, removes the sign-in record and every record of the user for good, and clears the session cookie.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Deleted and signed out"),
            @ApiResponse(responseCode = "403", description = "Wrong password; nothing was deleted"),
            @ApiResponse(responseCode = "429", description = "Too many wrong passwords; see Retry-After")
    })
    public ResponseEntity<Void> deleteAccount(@Valid @RequestBody DeleteAccountRequestVO request, Principal principal) {
        accountDataService.delete(principal.getName(), request.password());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, sessionCookie.clear()).build();
    }
}
