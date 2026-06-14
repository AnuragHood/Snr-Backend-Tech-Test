# Verification Checklist

## Pre-submission Verification Steps

### 1. Build & Compile
```powershell
cd C:\code\Snr-Backend-Tech-Test
mvnw.cmd clean compile
```
**Expected**: BUILD SUCCESS, no compilation errors

### 2. Run All Tests
```powershell
mvnw.cmd test
```
**Expected**: 
- Tests run: 82
- Failures: 0
- Errors: 0
- BUILD SUCCESS

### 3. Start Application
```powershell
mvnw.cmd spring-boot:run
```
**Expected**:
- Application starts on port 8080
- Seed data loads (5 employees, 5 shifts, 1 schedule)
- RuleEngine initialized with 6 rules

### 4. API Verification (in separate terminal)
```powershell
.\test-api.ps1
```
**Expected**: All tests pass

---

## Manual API Verification

### Test 1: Get Employees
```
GET http://localhost:8080/employees
```
**Expected**: 5 employees returned

### Test 2: Get Schedule
```
GET http://localhost:8080/schedules/sch-01
```
**Expected**: Schedule with 5 shifts, 0 initial assignments

### Test 3: Valid Assignment
```
POST http://localhost:8080/schedules/sch-01/assign
Body: {"employeeId": "emp-01", "shiftId": "shf-03"}
```
**Expected**: 201 Created (emp-01 has SUPERVISOR skill for shf-03)

### Test 4: SKILL_MISMATCH
```
POST http://localhost:8080/schedules/sch-01/assign
Body: {"employeeId": "emp-03", "shiftId": "shf-01"}
```
**Expected**: 400 Bad Request (emp-03 lacks FORKLIFT_CERTIFIED)

### Test 5: OVERLAP Violation
```
POST http://localhost:8080/schedules/sch-01/assign
Body: {"employeeId": "emp-01", "shiftId": "shf-01"}
```
**Expected**: 400 Bad Request (shf-01 overlaps with shf-03 already assigned)

### Test 6: Check Conflicts
```
GET http://localhost:8080/schedules/sch-01/conflicts
```
**Expected**: UNDERSTAFFED warnings for shifts below headcount

### Test 7: Auto-Assign
```
POST http://localhost:8080/schedules/sch-01/auto-assign
```
**Expected**: 200 OK with multiple assignments created

### Test 8: Employee Schedule
```
GET http://localhost:8080/employees/emp-01/schedule?week=2026-W14
```
**Expected**: List of assigned shifts for employee in that week

---

## Code Quality Checks

### Check for Compilation Warnings
```powershell
mvnw.cmd compile 2>&1 | Select-String -Pattern "warning"
```
**Expected**: No critical warnings

### Verify Test Coverage
```powershell
mvnw.cmd test
```
**Tests by Category**:
- Unit Tests (Business Rules):
  - OverlapRuleTest: 6 tests
  - RestPeriodRuleTest: 6 tests
  - WeeklyHoursRuleTest: 6 tests
  - SkillMatchRuleTest: 8 tests
  - HeadcountRuleTest: 6 tests
  - AvailabilityRuleTest: 14 tests (including overnight shifts)
- Integration Tests (API Endpoints):
  - EmployeeControllerIntegrationTest: 7 tests
  - ShiftControllerIntegrationTest: 7 tests
  - ScheduleControllerIntegrationTest: 21 tests
- Context Test: 1 test
- **Total: 82 tests**

---

## Files Created/Modified

### Source Files (47 Java files)
- [x] ShiftSchedulingApplication.java
- [x] config/DataInitializer.java
- [x] controller/EmployeeController.java
- [x] controller/ShiftController.java
- [x] controller/ScheduleController.java
- [x] domain/Employee.java
- [x] domain/Shift.java
- [x] domain/Schedule.java
- [x] domain/Assignment.java
- [x] domain/ContractType.java
- [x] domain/TimeWindow.java
- [x] dto/request/* (4 files)
- [x] dto/response/* (7 files)
- [x] exception/* (7 files)
- [x] repository/* (4 files)
- [x] rules/* (10 files)
- [x] service/* (4 files)

### Test Files (9 test classes)
- [x] rules/OverlapRuleTest.java
- [x] rules/RestPeriodRuleTest.java
- [x] rules/WeeklyHoursRuleTest.java
- [x] rules/SkillMatchRuleTest.java
- [x] rules/HeadcountRuleTest.java
- [x] rules/AvailabilityRuleTest.java
- [x] controller/EmployeeControllerIntegrationTest.java
- [x] controller/ShiftControllerIntegrationTest.java
- [x] controller/ScheduleControllerIntegrationTest.java

### Documentation
- [x] README.md - Updated with full documentation
- [x] SOLUTION.md - Architecture decisions documented
- [x] test-api.ps1 - API verification script
- [x] VERIFICATION.md - This checklist

---

## Submission Checklist

- [ ] All tests pass (43/43)
- [ ] Application starts successfully
- [ ] All 12 endpoints working
- [ ] All 6 business rules enforced
- [ ] Auto-assign algorithm working
- [ ] SOLUTION.md completed
- [ ] README.md updated
- [ ] Code pushed to GitHub
- [ ] Repository is public
- [ ] Evaluator GitHub usernames added as collaborators
- [ ] Repository link sent to evaluators

---

## Quick Commands Summary

```powershell
# Build
mvnw.cmd clean compile

# Test
mvnw.cmd test

# Run
mvnw.cmd spring-boot:run

# Package (JAR)
mvnw.cmd clean package -DskipTests

# Run JAR
java -jar target/shift-scheduling-1.0.0-SNAPSHOT.jar
```

