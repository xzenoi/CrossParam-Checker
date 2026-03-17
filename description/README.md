# CrossParam Checker

A Burp Suite extension for fast, systematic parameter behavior analysis. It automatically extracts parameters from HTTP requests, generates context-aware payloads based on value types, and sends them through configurable injection markers - helping you identify injection vulnerabilities early in testing.

## How It Works

CrossParam Checker performs a **Sniper-style attack**: it takes each parameter one at a time, applies every payload from the list to that parameter while keeping all other parameters at their original values, then moves on to the next parameter. This systematic approach lets you quickly observe how the server reacts to each payload per parameter and spot anomalies in status codes, response lengths, or timing.

The extension consists of three tabs: **Parameters**, **Resource Pool**, and **Settings**.

## Setup

No additional setup is required. Install the extension via **Extensions > Installed > Add**, select the JAR file, and it is ready to use.

To build from source (requires JDK 21):

```bash
./gradlew build
```

The JAR file will be at `build/libs/crossparamchecker.jar`.

## Usage

### Step 1: Send a Request

In any Burp Suite tool that displays HTTP messages (Proxy, Repeater, Target, Logger, etc.), right-click a request and select **Send to CrossParamChecker**. Choose a scope:

- **All parameters and cookies** - extracts URL query parameters, body parameters, and cookies
- **Parameters only** - extracts URL query and body parameters, skips cookies
- **Cookies only** - extracts cookies only

The extension supports the following body formats:
- `application/x-www-form-urlencoded`
- `application/json` (including nested objects and arrays with dot-notation paths, e.g. `user.address.city`, `tags[0]`)
- `multipart/form-data`

### Step 2: Review and Configure Parameters (Parameters Tab)

After sending a request, switch to the **CrossParamChecker** tab. The **Parameters** tab displays:

- **Left panel**: the original HTTP request (read-only, for reference)
- **Center panel**: the parameter table with columns Enable, Name, Value, Dictionary, and Additional Payloads
- **Right panel**: the payload list for the currently selected parameter

![Parameters tab with dictionary selection](screens/parameters%20(change%20list).png)

#### Parameter Table

Each extracted parameter is shown as a row in the table:

- **Enable** checkbox - toggle whether this parameter will be included in the attack. Disabled parameters are skipped entirely.
- **Name** - the parameter name (e.g. `id`, `date`, `session`).
- **Value** - the parameter value with injection markers. By default, markers `§§` are placed at the end of the value (e.g. `1000§§`), meaning payloads will be appended. Double-click the Value cell to open the **Marker Editor** and reposition markers.
- **Dictionary** - select which payload dictionary to use for this parameter. Options include `None`, `Default`, and any custom dictionaries created in the Settings tab.
- **Additional Payloads** - shows the auto-generated payloads based on value type detection (read-only preview).

#### Marker Editor

Double-click the **Value** cell to open the marker editor dialog. Use the `§` character to define injection positions:

- `value§§` - payload is appended after the value (default)
- `§value§` - payload replaces the entire value
- `§va§lue` - payload replaces the part between markers
- Multiple marker pairs are supported - each pair creates a separate injection position

![Marker editor dialog](screens/parameters%20(edit%20marker).png)

#### Payload List

The right panel shows all payloads that will be sent for the selected parameter. This list is composed of two sections:

1. **Auto-generated payloads** (top of the list) - generated based on value type detection. These always replace the original value using `§value§` markers, regardless of user-defined markers. For example, for a numeric parameter `id=1000`, the extension generates `999`, `1001`, `500`, `0`, `-1`, `null`, `1/0`, and a JSON type confusion payload `[Json:quoted:1000]`.

2. **Dictionary and user payloads** (bottom of the list) - loaded from the selected dictionary and/or added manually. These use the markers defined in the Value column.

![Parameters tab with predefined payloads](screens/parameters%20(predefined%20payloads).png)

You can modify the payload list using the buttons:

- **Paste** - paste payloads from the clipboard (one per line)
- **Remove** - remove selected payloads
- **Deduplicate** - remove duplicate entries
- **Reset** - restore the payload list to its auto-generated state
- **Add** - type a new payload in the text field and add it to the list
- **Add from list...** - add all entries from a saved dictionary

#### Type-Aware Payload Generation

The extension detects the type of each parameter value and generates additional payloads automatically:

| Value Type | Auto-Generated Payloads |
|---|---|
| **Number** (e.g. `1000`) | `N-1`, `N+1`, `N/2`, `0`, `-1`, `null`, `1/0` |
| **Date** (e.g. `10/02/2029`) | `-1 day`, `+1 day`, `-1 month` (preserving the original format) |
| **String** | Dictionary payloads only (no type-specific payloads) |
| **JSON number** (e.g. `"id": 1000`) | Number payloads + type confusion test (`"1000"` as string instead of `1000` as number) |
| **JSON string** (e.g. `"name": "test"`) | Type confusion test (`1` as number instead of `"test"` as string) + number/date payloads if the string content looks like a number or date |

Supported date formats include: ISO 8601 (`yyyy-MM-dd'T'HH:mm:ss`), ISO with timezone and milliseconds, European (`dd/MM/yyyy`, `dd.MM.yyyy`), US (`MM/dd/yyyy`), Unix timestamps, RFC 2822, and more.

### Step 3: Configure Resource Pool (Resource Pool Tab)

The **Resource Pool** tab controls how requests are sent during the attack.

![Resource Pool tab](screens/resource%20pool.png)

You can either select an existing resource pool or create a new one with custom settings:

- **Maximum concurrent requests** - number of requests sent in parallel (default: 10). Set to 1 for sequential execution.
- **Delay between requests** - add a fixed or random delay (in milliseconds) between requests to avoid rate limiting or server overload.
- **Fixed / With random variations** - choose whether the delay is constant or randomized.

Resource pool configurations persist across Burp sessions.

### Step 4: Manage Payload Dictionaries (Settings Tab)

The **Settings** tab lets you create and manage reusable payload dictionaries.

![Settings tab with dictionaries](screens/settings.png)

- **Dictionaries panel** (left) - lists all available dictionaries. Use **Add** and **Delete** buttons to manage them. The `Default` dictionary cannot be deleted.
- **Dictionary entries panel** (right) - shows and edits the payloads in the selected dictionary.

The built-in **Default** dictionary includes common injection test strings: special characters (`'`, `"`, `` ` ``, `;`), angle brackets, parentheses, null bytes (`%00`), CRLF sequences (`%0a`, `%0d`), path traversal (`../`, `..\`), template expressions (`{{7*7}}`, `${7*7}`, `<%= 7*7 %>`), XSS vectors (`<script>alert(1)</script>`), SQL injection probes (`' OR 1=1--`), command injection (`; ls`, `| cat /etc/passwd`), and more.

Dictionary entry management:

- **Paste** - paste entries from clipboard (one per line)
- **Load...** - load entries from a text file (one per line, UTF-8)
- **Remove** - remove selected entries
- **Clear** - remove all entries
- **Deduplicate** - remove duplicate entries
- **Add** - type a new entry and add it
- **Add from list...** - import entries from another dictionary

All dictionaries persist across Burp sessions automatically.

### Step 5: Start the Attack

Click the **Start Check** button at the top of the Parameters tab. A new **Results** window opens showing attack progress in real time.

### Step 6: Analyze Results (Results Window)

The Results window displays each request/response pair as a row in the table.

![Results window showing attack progress](screens/results%201.png)

#### Results Table Columns

- **#** - sequential request number
- **Parameter** - the parameter being tested
- **Position** - the value with markers showing where the payload was injected. Auto-generated payloads show `§value§` (full replacement), while dictionary payloads show `value§§` (append).
- **Payload** - the payload that was sent
- **Status** - HTTP response status code, or `ERROR` if the request failed
- **Length** - response body length in bytes
- **Time (ms)** - round-trip time in milliseconds
- **Time of day** - timestamp when the request was sent

Click any row to inspect the full HTTP request and response in the editors below the table. The table supports column sorting by clicking on column headers.

![Results window with request/response inspection](screens/results%202.png)

#### Filtering

The top bar provides filtering controls:

- **Status code checkboxes** (2xx, 3xx, 4xx, 5xx, ERROR) - show or hide results by status code group. Changes apply immediately.
- **Match string** - filter results by a text string found in the request or response content. Enter a search term and click **Apply**.
- **Case sensitive** - toggle case-sensitive matching
- **Negative** - invert the match (show results that do NOT contain the string)

#### Controls

- **Pause / Resume** - pause and resume the attack at any time
- **Export CSV** - export the currently filtered results to a CSV file

### JSON-Specific Behavior

For JSON request bodies, the extension provides specialized payload handling:

- **`[Json:unquoted:1]`** - replaces the original value with the unquoted number `1`, testing type confusion (e.g. changing `"id":"1000"` to `"id":1`).
- **`[Json:quoted:N]`** - wraps the number `N` in quotes, testing type confusion in the opposite direction (e.g. changing `"id":1000` to `"id":"1000"`).
- **Dictionary/user payloads** - injected as raw strings into the JSON value without additional escaping of sequences like `\r\n`, `\t`, etc. Only `"` and `\` characters are escaped when the payload is appended to an existing value, to maintain valid JSON syntax.
