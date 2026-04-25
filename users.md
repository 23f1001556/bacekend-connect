# User Domain Documentation

This document outlines the operations available to standard users within the `Users` domain, implemented in the `UserService`, `UserRepository`, and `SocialLinkService`.

## User Operations

### 1. Onboarding & Registration
*   **Register User**: Allows a new user to create a profile using their Google authentication details.
    *   *Service Method*: `registerUser(UserRegistrationDTO registrationDTO)`
    *   *Logic*: Automatically extracts the **College ID** and **Username** from the email prefix (e.g., `23f1001556` from `23f1001556@email`).
    *   *Details*: Automatically assigns the `NORMAL_USER` role and `ACTIVE` status.

### 2. Profile Management
*   **Get Own/Other Profile**: Fetch user details by their unique ID or username.
    *   *Service Methods*: `getUserById(UUID userId)`, `getUserByUsername(String username)`
*   **Update Profile**: Allows users to update their personal information.
    *   *Service Method*: `updateProfile(UUID userId, UserPortfolioDTO updateDTO)`
*   **Delete Account**: Allows a user to permanently delete their own account.
    *   *Service Method*: `deleteOwnAccount(UUID userId)`

### 3. Discovery & Networking
*   **Search Users**: Search for other users by their first name, last name, or username.
    *   *Service Method*: `searchUsers(String query)`

## API Endpoints (`/api/users`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| POST | `/register` | Register a new user using `UserRegistrationDTO`. |
| GET | `/profile/{username}` | Get public profile data (Includes subjects, social links, and skills). |
| PUT | `/profile` | Update own profile (Requires `X-User-Id` header). |
| GET | `/search` | Search users by name/username using `?query=...`. |
| GET | `/check-username` | Check if a username is available using `?username=...`. |
| DELETE | `/profile` | Delete own account (Requires `X-User-Id` header). |

## Social Link Endpoints (`/api/users/social-links`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| POST | `/` | Add a new social link. |
| PUT | `/{linkId}` | Update an existing social link. |
| DELETE | `/{linkId}` | Delete a social link. |
| GET | `/` | Get all social links for the authenticated user. |

## Excluded (Admin-Only) Operations
The following operations are **not** available through standard user services:
*   **Global User Listing**: Fetching all users in the system.
*   **Role Management**: Promoting or demoting users.
*   **Status Management**: Manually banning or suspending users.
