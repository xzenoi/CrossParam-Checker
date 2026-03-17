# CrossParam Checker

A Burp Suite extension for fast, systematic parameter behavior analysis. It automatically extracts parameters from HTTP requests, generates context-aware payloads based on value types, and sends them through configurable injection markers - helping you identify injection vulnerabilities early in testing.

## What It Does

CrossParam Checker streamlines the initial phase of parameter testing. Instead of manually crafting payloads for each parameter, the extension:

1. **Extracts all parameters** from a request (URL query, form body, JSON body, multipart, cookies)
2. **Detects value types** (number, date, string) and generates type-specific boundary payloads
3. **Injects payloads** through user-configurable marker positions (Sniper-style, one parameter at a time)
4. **Displays results** in a dedicated window with filtering, sorting, and request/response inspection

This helps quickly reveal how the server reacts to special characters (quotes, null bytes, CRLF, template syntax, etc.) and boundary values (numeric edges, date shifts) - surfacing signs of injection vulnerabilities with minimal manual effort.

## Key Features

### Smart Parameter Extraction

- **JSON support**: Recursively walks nested JSON objects and arrays, extracting leaf values with dot-notation paths (e.g., `user.address.city`, `tags[0]`)
- **Supported body formats**: `application/x-www-form-urlencoded`, `application/json`, `multipart/form-data`

### Type-Aware Payload Generation

The extension detects the type of each parameter value and generates additional payloads automatically:

| Value Type | Auto-Generated Payloads |
|---|---|
| **Number** (e.g., `42`) | `N-1`, `N+1`, `N/2`, `0`, `-1`, `null`, `1/0` |
| **Date** (e.g., `2024-06-15`) | `-1 day`, `+1 day`, `-1 month` (in the original format) |
| **String** | Dictionary payloads only (no type-specific payloads) |
| **JSON number** | Number payloads + type confusion test (`"42"` instead of `42`) |
| **JSON string** | Type confusion test (`1` instead of `"value"`) + number/date payloads if applicable |

**Supported date formats**: ISO 8601 (`yyyy-MM-dd'T'HH:mm:ss`), ISO with timezone and milliseconds, European (`dd/MM/yyyy`, `dd.MM.yyyy`), US (`MM/dd/yyyy`), Unix timestamps, RFC 2822, and more.

**Dual marker strategy for numbers and dates**: Auto-generated boundary payloads (like `N-1`, `N+1`) replace the original value using `§value§` markers by default, while dictionary payloads append to the value using `value§§` markers. This ensures boundary tests substitute the value entirely, while special characters are appended to probe for injection points.


### Custom Payload Dictionaries

- Create, edit, and delete named payload dictionaries in the **Settings** tab
- Assign dictionaries per parameter in the **Parameters** tab
- A built-in **Default** dictionary includes common injection test strings (quotes, null bytes, CRLF, template expressions, XSS vectors, SQLi probes, command injection, etc.)
- Dictionaries persist across Burp sessions

## Installation

### Manual Installation

1. Download the latest JAR from the [Releases](../../releases) page, or build from source
2. In Burp Suite, go to **Extensions > Installed > Add**
3. Select the JAR file and click **Next**

### Building from Source

Requires JDK 21.

```bash
./gradlew build
```

The JAR file will be at `build/libs/crossparamchecker.jar`.

## Usage

1. In Burp Suite (Proxy, Repeater, or any tool with HTTP messages), right-click a request
2. Select **Send to CrossParamChecker** and choose a scope:
   - **All parameters and cookies**
   - **Parameters only**
   - **Cookies only**
3. Switch to the **CrossParamChecker** tab to review extracted parameters
4. Adjust payload markers, dictionaries, and payload lists as needed
5. Configure the resource pool in the **Resource Pool** tab (optional)
6. Click **Start Check**
