# Solution Documentation

## Candidate Information
- **Name**: Anurag Pathak(pathak.sn.anurag@gmail.com)
- **Date**: June 14, 2026
- **Time Spent**: ~4 hours

---

## 1. Quick Start

### Prerequisites
- **Java 21+** (verify with `java -version`)
- **Maven 3.9+** (or use included Maven wrapper)

### Run the Application
```bash
# Windows (using Maven wrapper)
.\mvnw.cmd spring-boot:run

# Windows (using Maven directly)
mvn spring-boot:run

# Unix/Mac
./mvnw spring-boot:run
```

### Access the API
```
Base URL: http://localhost:8080

# Verify it's running
curl http://localhost:8080/employees

# Expected: JSON array with 5 seed employees
```

### Run Tests
```bash
mvn test
# Expected: 82 tests, 0 failures
```

---

## 2. Architecture Overview

### High-Level Architecture
```
┌─────────────────────────────────────────────────────────────────────────────────┐
│                                  CLIENT                                          │
│                        (Postman / curl / Frontend)                              │
└───────────────────────────────────────┬─────────────────────────────────────────┘
                                        │ HTTP/REST
                                        ▼
┌─────────────────────────────────────────────────────────────────────────────────┐
│                              CONTROLLER LAYER                                    │
│  ┌─────────────────────┐  ┌─────────────────────┐  ┌─────────────────────┐     │
│  │  EmployeeController │  │   ShiftController   │  │ ScheduleController  │     │
│  │    /employees       │  │      /shifts        │  │    /schedules       │     │
│  └──────────┬──────────┘  └──────────┬──────────┘  └──────────┬──────────┘     │
│             │DTO                     │DTO                     │DTO             │
└─────────────┼────────────────────────┼────────────────────────┼─────────────────┘
              │                        │                        │
              ▼                        ▼                        ▼
┌─────────────────────────────────────────────────────────────────────────────────┐
│                               SERVICE LAYER                                      │
│  ┌─────────────────────┐  ┌─────────────────────┐  ┌─────────────────────┐     │
│  │   EmployeeService   │  │    ShiftService     │  │  ScheduleService    │     │
│  └─────────────────────┘  └─────────────────────┘  └──────────┬──────────┘     │
│                                                               │                 │
│                                                    ┌──────────┴──────────┐     │
│                                                    │  AutoAssignService  │     │
│                                                    └──────────┬──────────┘     │
│                                                               │                 │
│  ┌────────────────────────────────────────────────────────────┼───────────────┐│
│  │                        RULES ENGINE                        │               ││
│  │  ┌─────────────────────────────────────────────────────────▼─────────────┐││
│  │  │                        RuleEngine                                     │││
│  │  │              (Orchestrates all Rule implementations)                  │││
│  │  └─────────────────────────────────────────────────────────┬─────────────┘││
│  │    ┌──────────┬──────────┬──────────┬──────────┬──────────┬┴────────┐    ││
│  │    ▼          ▼          ▼          ▼          ▼          ▼         │    ││
│  │ ┌──────┐ ┌────────┐ ┌────────┐ ┌───────┐ ┌─────────┐ ┌──────────┐  │    ││
│  │ │Overlap│ │  Rest  │ │Weekly │ │ Skill │ │Headcount│ │Availability│ │    ││
│  │ │ Rule │ │Period  │ │ Hours │ │ Match │ │  Rule   │ │   Rule    │  │    ││
│  │ │      │ │ Rule   │ │ Rule  │ │ Rule  │ │(WARNING)│ │           │  │    ││
│  │ └──────┘ └────────┘ └────────┘ └───────┘ └─────────┘ └──────────┘  │    ││
│  └────────────────────────────────────────────────────────────────────┘    ││
│                                                                             ││
└─────────────────────────────────────────────────────────────────────────────┘│
              │                        │                        │               │
              ▼                        ▼                        ▼               │
┌─────────────────────────────────────────────────────────────────────────────────┐
│                             REPOSITORY LAYER                                     │
│  ┌─────────────────────┐  ┌─────────────────────┐  ┌─────────────────────┐     │
│  │  EmployeeRepository │  │   ShiftRepository   │  │ ScheduleRepository  │     │
│  │  (ConcurrentHashMap)│  │  (ConcurrentHashMap)│  │ (ConcurrentHashMap) │     │
│  └─────────────────────┘  └─────────────────────┘  └─────────────────────┘     │
│                                                    ┌─────────────────────┐     │
│                                                    │AssignmentRepository │     │
│                                                    │ (ConcurrentHashMap) │     │
│                                                    └─────────────────────┘     │
└─────────────────────────────────────────────────────────────────────────────────┘
              │                        │                        │
              ▼                        ▼                        ▼
┌─────────────────────────────────────────────────────────────────────────────────┐
│                               DOMAIN LAYER                                       │
│  ┌─────────────────────┐  ┌─────────────────────┐  ┌─────────────────────┐     │
│  │      Employee       │  │        Shift        │  │      Schedule       │     │
│  │  - id, name, email  │  │  - id, start, end   │  │  - id, name, dates  │     │
│  │  - contractType     │  │  - location         │  │  - shiftIds         │     │
│  │  - maxWeeklyHours   │  │  - requiredHeadcount│  └─────────────────────┘     │
│  │  - skills           │  │  - requiredSkills   │  └─────────────────────┘     │
│  │  - availability     │  └─────────────────────┘  ┌─────────────────────┐     │
│  └─────────────────────┘                           │     Assignment      │     │
│  ┌─────────────────────┐  ┌─────────────────────┐  │  - employeeId       │     │
│  │    ContractType     │  │     TimeWindow      │  │  - shiftId          │     │
│  │  FULL_TIME/PART_TIME│  │  startTime/endTime  │  └─────────────────────┘     │
│  └─────────────────────┘  └─────────────────────┘                               │
└─────────────────────────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

| Layer | Responsibility |
|-------|----------------|
| **Controller** | HTTP request handling, input validation, DTO conversion |
| **Service** | Business logic, rule orchestration, transaction boundaries |
| **Rules Engine** | Business rule evaluation, violation detection |
| **Repository** | Data access abstraction, in-memory storage |
| **Domain** | Core entities, value objects, business constraints |

### Package Structure
```
com.example.scheduling/
├── ShiftSchedulingApplication.java     # Entry point
├── config/                             # Configuration
│   └── DataInitializer.java           # Seed data loader
├── controller/                         # REST endpoints
│   ├── EmployeeController.java        # /employees
│   ├── ShiftController.java           # /shifts
│   └── ScheduleController.java        # /schedules
├── domain/                             # Core entities
│   ├── Employee.java
│   ├── Shift.java
│   ├── Schedule.java
│   ├── Assignment.java
│   ├── ContractType.java              # Enum
│   └── TimeWindow.java                # Value object (record)
├── dto/
│   ├── request/                        # Input DTOs
│   │   ├── CreateEmployeeRequest.java
│   │   ├── CreateShiftRequest.java
│   │   ├── CreateScheduleRequest.java
│   │   └── AssignmentRequest.java
│   └── response/                       # Output DTOs
│       ├── EmployeeResponse.java
│       ├── ShiftResponse.java
│       ├── ScheduleResponse.java
│       ├── AssignmentResponse.java
│       ├── ConflictResponse.java
│       ├── ViolationResponse.java
│       └── ErrorResponse.java
├── exception/                          # Error handling
│   ├── GlobalExceptionHandler.java
│   ├── EmployeeNotFoundException.java
│   ├── ShiftNotFoundException.java
│   ├── ScheduleNotFoundException.java
│   ├── AssignmentNotFoundException.java
│   ├── RuleViolationException.java
│   └── DuplicateEntityException.java
├── repository/                         # Data access
│   ├── EmployeeRepository.java
│   ├── ShiftRepository.java
│   ├── ScheduleRepository.java
│   └── AssignmentRepository.java
├── rules/                              # Business rules
│   ├── Rule.java                       # Interface
│   ├── RuleEngine.java                 # Orchestrator
│   ├── RuleContext.java                # Evaluation context
│   ├── Violation.java                  # Violation model
│   ├── OverlapRule.java                # RULE-01
│   ├── RestPeriodRule.java             # RULE-02
│   ├── WeeklyHoursRule.java            # RULE-03
│   ├── SkillMatchRule.java             # RULE-04
│   ├── HeadcountRule.java              # RULE-05
│   └── AvailabilityRule.java           # RULE-06
└── service/                            # Business logic
    ├── EmployeeService.java
    ├── ShiftService.java
    ├── ScheduleService.java
    └── AutoAssignService.java
```

---

## 3. Key Design Decisions

### 3.1 Domain Model Structure

**Decision**: Rich domain entities with encapsulated validation and behavior.

**Implementation**:
```java
@Getter
@Builder
public class Employee {
    private final String id;
    private final String name;
    // ... fields
    
    // Domain behavior
    public boolean hasSkill(String skill) { ... }
    public boolean hasAllSkills(List<String> skills) { ... }
    public boolean isAvailableAt(LocalDateTime dateTime, Duration duration) { ... }
}
```

**Rationale**:
- Entities validate their own invariants (not-null, ranges)
- Methods encapsulate domain logic (`hasAllSkills`, `isAvailableAt`)
- Immutable collections prevent external modification
- Builder pattern enables clean construction

### 3.2 Rules Engine (Strategy Pattern)

**Decision**: Each business rule is an independent `Rule` implementation.

**Implementation**:
```java
public interface Rule {
    List<Violation> evaluate(RuleContext context);
    String getRuleName();
    default int getPriority() { return 100; }
}

@Component
public class SkillMatchRule implements Rule {
    @Override
    public List<Violation> evaluate(RuleContext context) {
        // Rule-specific logic
    }
}

@Component
public class RuleEngine {
    private final List<Rule> rules; // Auto-injected by Spring
    
    public List<Violation> evaluateAssignment(RuleContext context) {
        return rules.stream()
            .sorted(Comparator.comparingInt(Rule::getPriority))
            .flatMap(rule -> rule.evaluate(context).stream())
            .collect(Collectors.toList());
    }
}
```

**Rationale**:
- **Open/Closed Principle**: Add new rules without modifying existing code
- **Single Responsibility**: Each rule handles one concern
- **Testability**: Rules are independently unit testable
- **Auto-discovery**: Spring automatically wires all `Rule` implementations

### 3.3 In-Memory Storage

**Decision**: Use `ConcurrentHashMap` with secondary indexes.

**Implementation**:
```java
@Repository
public class EmployeeRepository {
    private final ConcurrentHashMap<String, Employee> store = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> emailIndex = new ConcurrentHashMap<>();
    
    public Employee save(Employee employee) {
        store.put(employee.getId(), employee);
        emailIndex.put(employee.getEmail(), employee.getId());
        return employee;
    }
    
    public Optional<Employee> findByEmail(String email) {
        String id = emailIndex.get(email);
        return id != null ? findById(id) : Optional.empty();
    }
}
```

**Rationale**:
- Thread-safe without external synchronization
- O(1) lookups via primary and secondary indexes
- Defensive copies on reads prevent modification
- No external dependencies per requirements

### 3.4 DTO Mapping Strategy

**Decision**: Static factory methods in response DTOs.

**Implementation**:
```java
@Value
@Builder
public class EmployeeResponse {
    String id;
    String name;
    // ...
    
    public static EmployeeResponse fromEntity(Employee employee) {
        return EmployeeResponse.builder()
            .id(employee.getId())
            .name(employee.getName())
            // ...
            .build();
    }
}
```

**Rationale**:
- Collocated conversion logic (in response class)
- Type-safe mapping
- No reflection-based mappers (MapStruct/ModelMapper)
- Clear, auditable transformation

---

## 4. Business Rules Implementation

### Rule Evaluation Flow

```
┌─────────────────────────────────────────────────────────────────┐
│                    POST /schedules/{id}/assign                   │
│                    {"employeeId", "shiftId"}                     │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│                      ScheduleService                             │
│  1. Validate schedule, employee, shift exist                    │
│  2. Check shift belongs to schedule                             │
│  3. Check for duplicate assignment                              │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Build RuleContext                             │
│  - assignment (the new one)                                     │
│  - employee (loaded entity)                                     │
│  - shift (loaded entity)                                        │
│  - schedule (loaded entity)                                     │
│  - allScheduleAssignments (including new one)                   │
│  - allScheduleShifts (for cross-reference)                      │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                                ▼
┌─────────────────────────────────────────────────────────────────┐
│                      RuleEngine.evaluateAssignment()             │
│                                                                  │
│  for each rule (sorted by priority):                            │
│    ┌─────────────────────────────────────────────────────────┐  │
│    │  SkillMatchRule (priority: 5)                           │  │
│    │  → Check employee has all required shift skills         │  │
│    └──────────────────────────────┬──────────────────────────┘  │
│                                   │ if violation: add to list   │
│    ┌─────────────────────────────────────────────────────────┐  │
│    │  OverlapRule (priority: 10)                             │  │
│    │  → Check for time overlap with employee's other shifts  │  │
│    └──────────────────────────────┬──────────────────────────┘  │
│                                   │ if violation: add to list   │
│    ┌─────────────────────────────────────────────────────────┐  │
│    │  AvailabilityRule (priority: 15)                        │  │
│    │  → Check shift within employee's availability           │  │
│    └──────────────────────────────┬──────────────────────────┘  │
│                                   │ if violation: add to list   │
│    ┌─────────────────────────────────────────────────────────┐  │
│    │  RestPeriodRule (priority: 20)                          │  │
│    │  → Check 11+ hours between shifts                       │  │
│    └──────────────────────────────┬──────────────────────────┘  │
│                                   │ if violation: add to list   │
│    ┌─────────────────────────────────────────────────────────┐  │
│    │  WeeklyHoursRule (priority: 30)                         │  │
│    │  → Check rolling 7-day hour limit                       │  │
│    └──────────────────────────────┬──────────────────────────┘  │
│                                   │ if violation: add to list   │
│    ┌─────────────────────────────────────────────────────────┐  │
│    │  HeadcountRule (priority: 100)                          │  │
│    │  → Check minimum staffing (WARNING only)                │  │
│    └──────────────────────────────┬──────────────────────────┘  │
│                                   │ if understaffed: add warning│
└───────────────────────────────────┼─────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Check Results                                 │
│                                                                  │
│  if (any violation has severity == "ERROR"):                    │
│    → throw RuleViolationException(violations)                   │
│    → HTTP 400 Bad Request with violation details                │
│  else:                                                          │
│    → Save assignment to repository                              │
│    → HTTP 201 Created                                           │
└─────────────────────────────────────────────────────────────────┘
```

### Violation Model

```java
public class Violation {
    private final String rule;           // e.g., "OVERLAP"
    private final String severity;       // "ERROR" or "WARNING"
    private final String message;        // Human-readable
    private final String affectedEmployeeId;
    private final List<String> affectedShiftIds;
    
    // Factory methods for consistent creation
    public static Violation overlap(employeeId, name, shift1, shift2, date) { ... }
    public static Violation restViolation(employeeId, name, shift1, shift2, hours) { ... }
    public static Violation skillMismatch(employeeId, name, shiftId, missingSkills) { ... }
    public static Violation understaffed(shiftId, required, actual) { ... }
    public static Violation availabilityViolation(employeeId, name, shiftId, reason) { ... }
    public static Violation weeklyHoursExceeded(employeeId, name, shiftId, total, max) { ... }
}
```

---

## 5. Auto-Assign Algorithm

### Algorithm Description

```
FUNCTION autoAssign(scheduleId):
    schedule ← loadSchedule(scheduleId)
    allShifts ← loadShifts(schedule.shiftIds)
    allAssignments ← loadAssignments(scheduleId)   // Mutable list
    allEmployees ← loadAllEmployees()
    
    // Find understaffed shifts, sorted by most understaffed first
    understaffedShifts ← []
    FOR EACH shift IN allShifts:
        currentCount ← countAssignments(shift.id, allAssignments)
        needed ← shift.requiredHeadcount - currentCount
        IF needed > 0:
            understaffedShifts.add((shift, needed))
    
    SORT understaffedShifts BY needed DESC  // Most critical first
    
    totalAssigned ← 0
    
    FOR EACH (shift, needed) IN understaffedShifts:
        // Find eligible employees (pre-filter)
        eligibleEmployees ← []
        FOR EACH employee IN allEmployees:
            IF NOT alreadyAssignedToShift(employee, shift, allAssignments)
               AND hasRequiredSkills(employee, shift)
               AND isAvailableOnShiftDay(employee, shift):
                   eligibleEmployees.add(employee)
        
        // Sort by fewest current assignments (fair distribution)
        SORT eligibleEmployees BY countAssignments(employee, allAssignments) ASC
        
        assigned ← 0
        FOR EACH employee IN eligibleEmployees:
            IF assigned >= needed:
                BREAK
            
            // Full rule validation via RuleEngine
            context ← buildRuleContext(employee, shift, schedule, allAssignments)
            violations ← ruleEngine.evaluate(context)
            
            IF NO ERROR violations:
                newAssignment ← createAssignment(employee.id, shift.id, scheduleId)
                save(newAssignment)
                allAssignments.add(newAssignment)  // Update working list
                assigned++
                totalAssigned++
        
        IF assigned < needed:
            LOG.warn("Shift {} still understaffed after auto-assign", shift.id)
    
    RETURN schedule with updated assignments
```

### Prioritization Strategy

| Priority | Criteria | Rationale |
|----------|----------|-----------|
| 1 | Most understaffed shifts first | Address critical coverage gaps |
| 2 | Employees with fewest assignments | Fair workload distribution |
| 3 | Pre-filter by skills/availability | Reduce unnecessary rule evaluations |

### Time Complexity Analysis

```
Let:
  S = number of understaffed shifts
  E = number of employees
  A = total assignments
  R = number of rules (constant = 6)

Outer loop: O(S)
  Finding eligible employees: O(E)
  Sorting eligible: O(E log E)
  Inner loop per shift: O(E)
    Rule evaluation: O(R × A) for overlap/rest checks
    
Total: O(S × E × (log E + R × A))

Simplified: O(S × E × A) where A ≤ S × headcount

For typical case (50 shifts, 100 employees, 100 assignments):
  O(50 × 100 × 100) = O(500,000) operations
  Executes in < 100ms
```

### Potential Optimizations

1. **Spatial indexing**: Pre-index shifts by day for faster overlap checks
2. **Employee eligibility cache**: Cache skill/availability matches
3. **Parallel evaluation**: Evaluate rules concurrently (but assignments must be sequential)
4. **Constraint propagation**: When assigning, propagate constraints to reduce search space
5. **Incremental updates**: Track changes instead of full re-evaluation

---

## 6. API Endpoints

### Endpoint Reference

| Method | Path | Description | Request Body | Response |
|--------|------|-------------|--------------|----------|
| `POST` | `/employees` | Create employee | `CreateEmployeeRequest` | `EmployeeResponse` (201) |
| `GET` | `/employees` | List all employees | - | `List<EmployeeResponse>` (200) |
| `GET` | `/employees/{id}` | Get employee by ID | - | `EmployeeResponse` (200/404) |
| `GET` | `/employees/{id}/schedule?week={w}` | Get employee's shifts | - | `List<ShiftResponse>` (200) |
| `POST` | `/shifts` | Create shift | `CreateShiftRequest` | `ShiftResponse` (201) |
| `GET` | `/shifts` | List shifts | `?scheduleId=` (optional) | `List<ShiftResponse>` (200) |
| `GET` | `/shifts/{id}` | Get shift by ID | - | `ShiftResponse` (200/404) |
| `POST` | `/schedules` | Create schedule | `CreateScheduleRequest` | `ScheduleResponse` (201) |
| `GET` | `/schedules` | List all schedules | - | `List<ScheduleResponse>` (200) |
| `GET` | `/schedules/{id}` | Get schedule details | - | `ScheduleResponse` (200/404) |
| `POST` | `/schedules/{id}/assign` | Assign employee | `AssignmentRequest` | `AssignmentResponse` (201/400) |
| `DELETE` | `/schedules/{id}/assign` | Remove assignment | `AssignmentRequest` | - (204/404) |
| `GET` | `/schedules/{id}/conflicts` | Get violations | - | `ConflictResponse` (200) |
| `POST` | `/schedules/{id}/auto-assign` | Auto-assign | - | `ScheduleResponse` (200) |

### Example Requests/Responses

#### Create Assignment
```http
POST /schedules/sch-01/assign
Content-Type: application/json

{
  "employeeId": "emp-01",
  "shiftId": "shf-03"
}
```

**Success Response (201 Created)**:
```json
{
  "id": "asn-abc123",
  "employeeId": "emp-01",
  "shiftId": "shf-03",
  "scheduleId": "sch-01"
}
```

**Error Response (400 Bad Request - Rule Violation)**:
```json
{
  "timestamp": "2026-03-30T09:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Assignment violates 1 business rule(s)",
  "path": "/schedules/sch-01/assign",
  "violations": [
    {
      "rule": "SKILL_MISMATCH",
      "severity": "ERROR",
      "message": "Carol White lacks required skills for shift shf-01: FORKLIFT_CERTIFIED",
      "affectedEmployeeId": "emp-03",
      "affectedShiftIds": ["shf-01"]
    }
  ]
}
```

#### Get Conflicts
```http
GET /schedules/sch-01/conflicts
```

**Response (200 OK)**:
```json
{
  "scheduleId": "sch-01",
  "evaluatedAt": "2026-03-30T09:00:00Z",
  "totalViolations": 3,
  "violations": [
    {
      "rule": "UNDERSTAFFED",
      "severity": "WARNING",
      "message": "Shift shf-01 requires 2 employees but only 1 are assigned",
      "affectedEmployeeId": null,
      "affectedShiftIds": ["shf-01"]
    }
  ]
}
```

---

## 7. Trade-offs Made

| Decision | Alternative | Trade-off |
|----------|-------------|-----------|
| **In-memory storage** | PostgreSQL + JPA | ✓ Zero setup, fast ✗ Data lost on restart |
| **Greedy auto-assign** | Optimal CSP solver | ✓ Fast, simple ✗ May not find best solution |
| **Synchronous processing** | Async with message queue | ✓ Simple, immediate feedback ✗ Blocking on heavy loads |
| **Validate at assign time** | Pre-validate all possibilities | ✓ Always consistent ✗ Slower per assignment |
| **Rolling 7-day window** | Calendar week (Mon-Sun) | ✓ More accurate fatigue tracking ✗ More complex |
| **All rules run always** | Short-circuit on first error | ✓ Complete feedback ✗ Slower when multiple violations |
| **ConcurrentHashMap** | Synchronized collections | ✓ Better concurrent performance ✗ No transactions |
| **Static factory for DTOs** | MapStruct/ModelMapper | ✓ Explicit, no magic ✗ More boilerplate |

---

## 8. Assumptions Made

| Assumption | Rationale |
|------------|-----------|
| **Shifts don't span multiple days** | Simplified availability checking; overnight shifts handled specially |
| **Skills are case-sensitive strings** | Simple string matching; no skill hierarchy |
| **Times are local (no timezone)** | Simplified time calculations; single-site assumption |
| **No authentication required** | Per requirements; out of scope |
| **Headcount has no upper limit** | Overstaffing allowed; only understaffing is flagged |
| **Week format is ISO 8601 (YYYY-Www)** | Standard format, clear definition of week boundaries |
| **IDs are immutable after creation** | Referential integrity; no cascading updates needed |
| **Single schedule per shift** | Shifts belong to exactly one schedule | 

---

## 9. Production Readiness Improvements

### Database Schema (PostgreSQL)

```sql
CREATE TABLE employees (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) UNIQUE NOT NULL,
    contract_type VARCHAR(20) NOT NULL,
    max_weekly_hours INT NOT NULL,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE employee_skills (
    employee_id UUID REFERENCES employees(id),
    skill VARCHAR(50) NOT NULL,
    PRIMARY KEY (employee_id, skill)
);

CREATE TABLE employee_availability (
    employee_id UUID REFERENCES employees(id),
    day_of_week INT NOT NULL, -- 1=Monday
    start_time TIME NOT NULL,
    end_time TIME NOT NULL
);

CREATE TABLE shifts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    start_datetime TIMESTAMP NOT NULL,
    end_datetime TIMESTAMP NOT NULL,
    location VARCHAR(200) NOT NULL,
    required_headcount INT NOT NULL
);

CREATE TABLE assignments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    employee_id UUID REFERENCES employees(id),
    shift_id UUID REFERENCES shifts(id),
    schedule_id UUID REFERENCES schedules(id),
    created_at TIMESTAMP DEFAULT NOW(),
    UNIQUE (employee_id, shift_id, schedule_id)
);

-- Indexes
CREATE INDEX idx_assignments_schedule ON assignments(schedule_id);
CREATE INDEX idx_assignments_employee ON assignments(employee_id);
CREATE INDEX idx_shifts_datetime ON shifts(start_datetime, end_datetime);
```

### Caching Strategy (Redis)

```java
@Cacheable(value = "employee-shifts", key = "#employeeId + '-' + #weekParam")
public List<Shift> getEmployeeSchedule(String employeeId, String weekParam) { ... }

@CacheEvict(value = "employee-shifts", allEntries = true)
public Assignment assignEmployee(...) { ... }
```

### Performance Optimizations (500 employees / 10,000 shifts)

1. **Pagination**: All list endpoints with `?page=0&size=50`
2. **Database indexes**: On foreign keys and date ranges
3. **Batch loading**: Pre-load entities instead of N+1 queries
4. **Rule result caching**: Cache skill/availability pre-checks
5. **Async auto-assign**: Queue-based with progress reporting

### Monitoring & Observability

```java
// Custom metrics
@Timed(name = "auto_assign_duration", description = "Auto-assign execution time")
public Schedule autoAssign(String scheduleId) { ... }

Counter.builder("assignments_created")
    .tag("schedule_id", scheduleId)
    .register(meterRegistry)
    .increment();
```

- **Metrics**: Micrometer + Prometheus
- **Tracing**: OpenTelemetry for request tracing
- **Health checks**: Spring Actuator `/actuator/health`
- **Logging**: Structured JSON logs with correlation IDs

### Security Considerations

- JWT authentication with role-based access
- Rate limiting: 100 requests/minute per user
- Input validation: Max lengths, format checks
- Audit logging: Who changed what, when
- HTTPS only in production

### API Versioning

```
/api/v1/employees
/api/v1/schedules/{id}/assign
```

---

## 10. Testing Strategy

### Unit Test Coverage

| Component | Tests | Coverage |
|-----------|-------|----------|
| OverlapRule | 6 | 100% |
| RestPeriodRule | 6 | 100% |
| WeeklyHoursRule | 6 | 100% |
| SkillMatchRule | 8 | 100% |
| HeadcountRule | 6 | 100% |
| AvailabilityRule | 14 | 100% |
| **Total Rules** | **46** | **100%** |

### Integration Test Coverage

| Controller | Tests | Scenarios |
|------------|-------|-----------|
| EmployeeController | 7 | CRUD, validation, schedule query |
| ShiftController | 7 | CRUD, filtering, validation |
| ScheduleController | 21 | Assignments, conflicts, auto-assign, business rules |
| **Total Integration** | **35** | **All endpoints covered** |

### Test Approach

```java
@Nested
@DisplayName("No Violations")
class NoViolations {
    @Test
    @DisplayName("Should pass when shifts don't overlap")
    void shouldPassWhenShiftsDontOverlap() {
        // Arrange
        Shift shift1 = createShift("shf-01", 6, 14);
        Shift shift2 = createShift("shf-02", 14, 22);
        // ... setup context
        
        // Act
        List<Violation> violations = rule.evaluate(context);
        
        // Assert
        assertTrue(violations.isEmpty());
    }
}

@Nested
@DisplayName("Violations")
class Violations {
    @Test
    @DisplayName("Should detect overlap when shifts conflict")
    void shouldDetectOverlap() {
        // Arrange, Act, Assert...
    }
}
```

### Integration Test Approach (Future)

```java
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class ScheduleControllerIntegrationTest {
    
    @Autowired MockMvc mockMvc;
    
    @Test
    void shouldRejectAssignmentWithSkillMismatch() throws Exception {
        mockMvc.perform(post("/schedules/sch-01/assign")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"employeeId": "emp-03", "shiftId": "shf-01"}
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.violations[0].rule").value("SKILL_MISMATCH"));
    }
}
```

### Test Data Management

```java
@Component
public class DataInitializer implements ApplicationRunner {
    @Override
    public void run(ApplicationArguments args) {
        // Load consistent seed data for testing
        createEmployees();  // 5 employees
        createShifts();     // 5 shifts
        createSchedule();   // 1 schedule
    }
}
```

---

## Summary

This solution demonstrates:

- ✅ **Clean Architecture**: Clear separation of concerns
- ✅ **SOLID Principles**: Especially Open/Closed for rules
- ✅ **Domain-Driven Design**: Rich domain model with behavior
- ✅ **Comprehensive Testing**: 82 tests (46 unit + 35 integration + 1 context)
- ✅ **Production Patterns**: Proper error handling, validation, logging
- ✅ **Extensibility**: Easy to add new rules or modify existing ones
- ✅ **Overnight Shift Support**: Proper handling of shifts spanning midnight

The implementation prioritizes **correctness** and **maintainability** over premature optimization, while providing a solid foundation for production scaling.
