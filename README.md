# Banking Management System

## TODO

1. Figure out what "transaction summary" for milestone-10 means
2. Create test suites for the following:
  - DbConnection.java
    - Ensure a Connection can be created 
    - Ensure created Connection has all the properties specified in db.properties
  - BankOperations.java
    - Test valid args call of all methods
      - Mocking database may be difficult because queries are in this class directly and not in separate "Repository" classes. Thus, maybe figure out how to do a testing H2 database like I did for demo Spring project 
    - Test that invalid args to each method throws the expected Exception
    - ? Ensure only one BankOperations instance can exist at once
  - InputUtility.java
    - user-input related; figure out if/how I can simulate user input for testing
  - Main.java
     - user-input related; figure out if/how I can simulate user input for testing

