# User stories

## US1 — Must have

As a student with multiple teaching sessions throughout the week, I need to view my timetable in a weekly calendar format so that I can organise my independent study around my scheduled sessions (M)

## US2 — Must have

As a student attending teaching sessions, I want to register my attendance by scanning a QR code and receive confirmation so that I know my attendance has been successfully recorded. (L)

## US3 — Should have

As a student who wants to monitor my academic engagement, I want to view a breakdown of my recorded and missing check ins by module so that I can identify and resolve attendance discrepancies (M)

## US4 — Won’t have

As a student who occasionally experiences unreliable internet connectivity on campus, I want to access my most recently loaded timetable without an internet connections o that I can still find my next teaching session (L)

## US5 — Could have

As a student who uses some university services more frequently than others, I want to customise my home screen shortcuts so that the services most relevant to me are immediately accessible (M)

## US6 — Must have

As a student who regularly checks the app between lectures, I want to see my next teaching session on the home screen so that I know when and where I need to be without searching through my timetable. (S)

## US7 — Should have

As a student who regularly uses several university services, I want to access Minerva and Outlook directly from the home screen so that I do not manually locate their websites (XS)

## MoSCoW priorities

- Must have
- Should have
- Could have
- Won’t have

## Acceptance criteria


### US1

- Given the student has scheduled teaching sessions, when they view their weekly timetable, all sessions for the selected week are displayed with module names, start times, end times and locations.
- Given the student is viewing the current week, when they navigate to another week, the timetable displays the sessions belonging to the selected week
- Given the selected week contains no teaching student, if the student views that week, an empty timetable is displayed

### US2

- Given the student has not registered attendance for a scheduled session, when they scan a valid QR code associated with the correct room, their check in is recorded and a success confirmation is displayed
- Given the student has already checked into a session, if they scan the QR code again, they are informed that they already have checked in and no duplicate record is created
- Given the student has not granted camera access, when they attempt to scan a QR code, the application informs them that camera permissions are required.

### US6

- Given the student has an upcoming teaching session, when they open the application, the home screen displays their next sessions module name, start time and location.
- Given a scheduled teaching session has ended, if the student views the home screen, their next upcoming session is displayed rather than the completed session.
- Given that the student has no further scheduled teaching sessions, when they open the application, aw message indicates that there are no upcoming sessions.
