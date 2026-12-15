
Overall

- To much role-playing language like "a small console tool for staff to manage everyday account activity" in slide 2. Keep it simple; keep it practical. No fluff


Slide 1)

- "Training Project / Core Java" is weirdly vague. Remove or replace with something a bit more specific
- Maybe add core java 8 since it's in the project's requirements?

Slide 2)

- The business need sounds too much like a pitch. The people I'm presenting too will be more than familiar with what the app is supposed to do. Shorten this scenario summary significantly or remove it. Write this as if the viewer will have watched a presentation for the same project ~40 times before. Don't be too terse, but be more efficient and use less fluff and role-playing
- Separating the key features into customer & account creation and viewing; deposits, withdrawals, and transfers; and audit trails is great. Focus more on these 


Slide 3)

- The top part which shows the overall structure and flow of the app is good.
- Perhaps domain classes section could be replaced with ERD or other class diagram as per the instructions? Could also be added as next slide without adding too much time to the presentation.


Between Slides 3 and 4)

Add a quick demo of the application. Cover these use cases:

1. Create Customer 
2. View Customer
3. Create 2 Accounts
4. Deposit & Withdraw
5. See updated Account balance
6. Transfer between Accounts
7. See Transaction history
8. View summary of transfer


Slide 4)

- Change the last bullet under "SQL & JDBC" to be green like the rest
- Keep examples of where exactly these concepts were applied handy. Doesn't need to be part of the slide; can just be off the dome. Preferrably, these examples could be what I just did in prior showcase
- Neither testing (JUnit & Mockito) nor logging (SLF4J + Logback) is mentioned. They should be.


Slide 5)

- Not many changes needed (other than AI product / model name at the bottom)
- Briefly mention Java 17, maven build tool, MySQL database, H2 in-memory database for testing, JUnit, Mockito, and Logback. The rest is less important to mention.


Slide 6)

- Remove "I stayed in the driver's seat" from title. I don't like it.
- Replace "Sample Prompt" with a prompt I actually used. Better yet, just pull up the README and talk about how I used AI to streamline the process of implementing a new feature to an existing codebase. Cover how I added logging AFTER I'd already completed all the base requirements by 1) using AI to review where logging would be most beneficial in BankOperations.java and 2) make those changes without affecting existing functionality.

