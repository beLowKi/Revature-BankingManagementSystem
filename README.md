# Banking Management System

TODO description

## AI-assisted Code Review Post-Milestone-10

After I had finished milestone 10 and created test cases verifying the desired functionality of the project, I decided to use an AI agent to conduct a code review for some extra practice using the tool. In the following section, the prompts I used as well as their responses are listed.

### Prompts Used 

Conduct a code review to ensure this project meets all the necessary requirements. Follow these steps:

1) Read the scenario and business specifications detailed in \<path-to-a-file\>
2) Look through the project. As you're doing so
    a) Identify any discrepancies between its implementation and the business requirements listed in the documentation
    b) Identify potential bugs, errors, or optimization opportunities
    c) List your findings in a table showing the location, description, and severity (scale of \[1-5\] with 5 meaning a critical flaw and/or failure to meet requirement(s))

Do not make any changes to the codebase, and remember that this project is meant to display an understanding of Core Java 8 fundamentals, JDBC, and MySQL. If a recommended change/optimization would go beyond that scope, include it in a separate "extras" table. 


**Response:**

## Code Review

The project covers most required workflows—customer/account management, deposits, withdrawals, transfers, and transaction history—but **does not currently meet the Core Java 8 and MySQL requirements reliably**. Several issues can prevent startup or make required operations fail.

Severity: **5** = critical/blocking; **1** = minor.

| Location | Finding | Severity |
|---|---|---:|
| `src/main/java/com/banking/BankOperations.java:90–93, 111–140, 144–147` | Schema initialization uses `CREATE INDEX IF NOT EXISTS` and `CREATE VIEW IF NOT EXISTS`, which MySQL does not accept in this form. Initialization can fail before the application starts. The H2 tests do not establish MySQL compatibility. | **5** |
| `src/main/java/com/banking/BankOperations.java:865–880` | `genTransactionRef()` calls `ResultSet.last()` on a result set created with the default forward-only type. JDBC drivers may reject that operation; deposits and withdrawals depend on this method. The H2 test setup explicitly requests a scrollable result set (`BankOperationsTest.java:860–867`), masking the production-driver risk. | **5** |
| `src/main/java/com/banking/Main.java:257, 475, 597`; `src/main/java/com/banking/utility/InputUtility.java:189, 295`; test sources | The project uses APIs newer than Java 8: `Optional.isEmpty()` (Java 11), `String.formatted()` (Java 15), `Stream.toList()` (Java 16), and `List.of()` in tests (Java 9). The POM also does not configure a Java 8 compiler level. This conflicts with the required Java 8 target. | **5** |
| `src/main/java/com/banking/BankOperations.java:639–646` | The transfer catch path wraps failures but does not explicitly roll back. The requirement calls for rollback on any failed transfer step; relying on connection close to resolve an active transaction is not a dependable substitute. | **4** |
| `src/main/resources/db.properties:2` | The configured database name is `bms`, while the specification requires `banking_db`. | **3** |
| `src/main/java/com/banking/BankOperations.java:275–278`; `src/main/java/com/banking/Main.java:190–192` | The console creates accounts with a zero balance, but the backend accepts and stores any supplied balance. The account-creation operation therefore does not enforce the required zero initial balance. | **3** |
| `src/main/java/com/banking/model/Account.java:18`; `src/main/java/com/banking/model/Transaction.java:18`; `src/main/java/com/banking/BankOperations.java:275–278, 412–425, 489–501` | Monetary values use `double` even though the database uses `DECIMAL(12,2)`. Floating-point representation can introduce rounding inconsistencies in balances and transaction records. | **3** |
| `src/main/java/com/banking/Main.java:153–168` | The existing-customer check compares an `Optional<Customer>` to `null`; it will not detect an absent customer. The foreign key prevents an invalid account from being stored, but the user gets a database error instead of the intended early validation. | **2** |
| `src/main/java/com/banking/BankOperations.java:538–543` | Transfer validation checks the sender number twice and never directly validates that the receiver number is positive. An invalid receiver is eventually rejected by the update, but with a generic backend error rather than clear input/account validation. | **2** |
| `src/main/java/com/banking/BankOperations.java:67–71`; `src/main/resources/db.properties:3–4` | The schema makes phone numbers unique, although the specification only requires unique email. This rejects customers the stated rules would otherwise allow. The resource file also contains a hard-coded database root credential; if it is valid or reused, it should be rotated and kept out of source control. | **2** |
| `src/main/java/com/banking/BankOperations.java:110–140`; `src/main/java/com/banking/model/TransactionSummary.java` | Transaction summaries are assembled through a SQL view rather than calculated with Java 8 Streams as described in the Core Java concepts. The code uses streams elsewhere for mapping, but does not appear to calculate transaction summaries with them. | **2** |

### Extras (beyond the stated learning-project scope)

| Location | Recommendation | Severity |
|---|---|---:|
| `src/main/java/com/banking/BankOperations.java:468–492, 553–605` | For real concurrent use, protect balance checks and updates against races—for example, with locking or conditional balance updates. Two simultaneous withdrawals/transfers could both pass the balance check before either deduction is applied. The specification explicitly places concurrency controls beyond this project’s core scope. | **4** |
| `src/main/java/com/banking/BankOperations.java:531–646` | For production banking, consider idempotency and stronger audit controls so retries or operational failures cannot create ambiguous duplicate transfers. These are also beyond the stated project scope. | **3** |

I made no code changes. I did not rerun the tests; the existing backend tests use H2 and include a workaround for the result-set behavior noted above, so they do not verify the MySQL runtime path.

## Follow-Up

All the issues identified by the model truly existed and were of the predicted severity--minus the one about using features of later Java versions because I misunderstood the project as requiring *only* Java 8 features. In response, I fixed the bugs/errors it found and verified that my tests were still passing.

Finally, I added test cases targeting these vulnerabilities--some of which I'm surprised weren't implemented already and illustrate a gap in the AI-generated test suite. For example, BankOperations.transfer takes 2 Account numbers for the sender and receiver. Both arguments must be positive integers, but the previous suite only verified the sending number.