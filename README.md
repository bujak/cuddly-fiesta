# Agent reklamacji produktu

Demo podejścia agentowego w Javie: REST API, które rozpatruje reklamacje produktu, łącząc
deterministyczne reguły biznesowe z agentem opartym o Claude API.

**Stack:** Java 25, Spring Boot 4.0, Spring Data JPA, H2 in-memory, Anthropic Java SDK.

> Aplikacja testowa/edukacyjna - zgodnie z założeniem nie zawiera warstwy bezpieczeństwa
> (uwierzytelnianie, autoryzacja, rate limiting). Skupia się na logice biznesowej.

## Logika decyzyjna

```
POST /api/complaints
        │
        ▼
┌───────────────────────────────┐
│ 1. Reguły automatyczne        │  kwota ≤ 100 zł ORAZ ≤ 14 dni od zakupu
│    (bez wywołania modelu)     │  ──► APPROVED (AUTOMATIC_RULES)
└───────────────┬───────────────┘
                │ nie spełnia warunków
                ▼
┌───────────────────────────────┐
│ 2. Agent Claude               │  pętla: model wybiera narzędzia, aplikacja je wykonuje
│    ocenia powód reklamacji    │  ──► APPROVE            ──► APPROVED (AI_AGENT)
│                               │  ──► ESCALATE_TO_HUMAN  ──► PENDING_MANUAL_REVIEW
└───────────────┬───────────────┘
                │ powód nieodpowiedni / wątpliwy / błąd integracji
                ▼
┌───────────────────────────────┐
│ 3. Człowiek                   │  POST /api/complaints/{id}/decision
│                               │  ──► APPROVED albo REJECTED (HUMAN)
└───────────────────────────────┘
```

Reguły z zadania i przyjęte założenia:

| Warunek | Rozstrzygnięcie |
|---|---|
| kwota ≤ 100 zł **i** ≤ 14 dni od zakupu | akceptacja automatyczna, bez wywołania modelu |
| kwota > 100 zł | ocena powodu przez agenta Claude |
| powód nieodpowiedni / niejasny / podejrzany | skierowanie do człowieka |
| kwota ≤ 100 zł, ale > 14 dni od zakupu | *(założenie)* także ocena przez agenta - reguła automatyczna nie ma zastosowania, więc sprawa wymaga oceny |

Agent celowo **nie odrzuca** reklamacji samodzielnie - odrzucenie jest decyzją człowieka.
Każdy problem (odmowa modelu, błąd API, przekroczenie limitu kroków) kończy się skierowaniem
sprawy do człowieka, nigdy wyjątkiem HTTP 500 dla klienta.

## Na czym polega „podejście agentowe”

Agent nie jest pojedynczym wywołaniem klasyfikatora. Model dostaje zestaw narzędzi i **sam
decyduje**, których i ile razy użyć, zanim podejmie decyzję. Aplikacja wykonuje narzędzia
lokalnie (client-side tool use) i zwraca wyniki do modelu.

Narzędzia (`com.example.complaints.agent.tool`):

| Narzędzie | Do czego służy |
|---|---|
| `get_order_details` | dane zamówienia z bazy - weryfikacja, czy kwota i data podane przez klienta się zgadzają |
| `get_customer_complaint_history` | historia reklamacji klienta - wykrywanie reklamacji seryjnych |
| `get_complaint_policy` | fragment regulaminu dla danego tematu |
| `submit_decision` | zamknięcie oceny: decyzja, kategoria, uzasadnienie, pewność |

Pętla (`ClaudeComplaintAgent`) kończy się, gdy model wywoła `submit_decision`, albo gdy
wyczerpie się limit obrotów (`complaints.agent.max-iterations`). Odpowiedź modelu wraca do
konwersacji przez `Message.toParam()`, co zachowuje bloki myślenia wymagane w kolejnych turach.

Cała ścieżka decyzyjna jest zapisywana w polu `agentTrace` i zwracana w odpowiedzi API -
widać, po jakie dane agent sięgnął i dlaczego zdecydował tak, a nie inaczej.

## Uruchomienie

### Backend

```bash
export ANTHROPIC_API_KEY=sk-ant-...      # opcjonalne, patrz niżej
mvn spring-boot:run
```

Aplikacja startuje na `http://localhost:8080`, konsola H2: `http://localhost:8080/h2-console`
(JDBC URL `jdbc:h2:mem:complaints`, użytkownik `sa`, puste hasło).

### Frontend

Panel webowy (React 19 + Vite 8 + Material UI 9) znajduje się w katalogu [`frontend/`](frontend/):

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173
```

Dev server proxuje `/api` na port 8080, więc backend musi działać równolegle.
Panel zawiera formularz zgłoszenia, listę reklamacji ze statusami oraz panel pracownika
do akceptacji/odrzucenia zgłoszeń skierowanych do weryfikacji - wraz z podglądem śladu
decyzyjnego agenta. Szczegóły: [`frontend/README.md`](frontend/README.md).

### Tryb bez klucza API

`complaints.agent.mode` przyjmuje `auto` (domyślnie), `claude` albo `heuristic`:

- **auto** - agent Claude, jeśli ustawiono `ANTHROPIC_API_KEY`; w przeciwnym razie lokalna
  heurystyka słów kluczowych (`HeuristicReasonEvaluator`),
- **claude** - zawsze Claude API,
- **heuristic** - zawsze heurystyka (używane w testach, brak kosztów i sieci).

Dzięki temu aplikację i testy da się uruchomić offline; pole `evaluatedBy` w odpowiedzi
pokazuje, która implementacja podjęła decyzję.

## API

| Metoda | Ścieżka | Opis |
|---|---|---|
| `POST` | `/api/complaints` | zgłoszenie reklamacji, decyzja synchroniczna (201) |
| `GET` | `/api/complaints/{id}` | pojedyncza reklamacja |
| `GET` | `/api/complaints?status=PENDING_MANUAL_REVIEW` | kolejka do weryfikacji przez człowieka |
| `POST` | `/api/complaints/{id}/decision` | decyzja pracownika (`APPROVED` / `REJECTED`) |
| `GET` | `/api/orders` | zamówienia demonstracyjne (numery do testów) |

### Przykład

```bash
curl -X POST localhost:8080/api/complaints \
  -H 'Content-Type: application/json' \
  -d '{
        "orderNumber": "ORD-1001",
        "amount": 1299.00,
        "reason": "Ekspres jest uszkodzony, przecieka woda z obudowy",
        "purchaseDate": "2026-07-25"
      }'
```

Odpowiedź (tryb heurystyczny - w trybie Claude `agentTrace` zawiera wywołania narzędzi):

```json
{
  "id": 4,
  "orderNumber": "ORD-1001",
  "amount": 1299.00,
  "status": "APPROVED",
  "decisionSource": "AI_AGENT",
  "evaluatedBy": "heuristic-evaluator",
  "category": "PRODUCT_DEFECT",
  "justification": "Powód opisuje wadę lub uszkodzenie produktu - reklamacja zasadna.",
  "confidence": 0.7,
  "agentTrace": [
    "START: ocena heurystyczna (tryb bez Claude API)",
    "REGUŁA: wykryto opis wady produktu (fraza: 'uszkodz')",
    "DECISION: APPROVE"
  ]
}
```

Dane demonstracyjne (`DemoDataInitializer`) zawierają m.in. zamówienia klienta `CUST-04`
z wcześniejszymi reklamacjami - dobry przypadek do sprawdzenia, jak agent korzysta
z `get_customer_complaint_history`.

## Konfiguracja

```yaml
complaints:
  auto-approval:
    max-amount: 100.00           # próg kwotowy automatycznej akceptacji
    max-days-since-purchase: 14  # okno czasowe w dniach
  agent:
    mode: auto                   # auto | claude | heuristic
    model: claude-opus-5
    effort: medium               # low | medium | high | xhigh | max
    max-tokens: 8000
    max-iterations: 8            # limit obrotów pętli agentowej
```

## Testy

```bash
mvn test
```

27 testów, wszystkie offline (bez wywołań Claude API):

- `AutoApprovalRulesTest` - progi kwoty i czasu, przypadki brzegowe,
- `HeuristicReasonEvaluatorTest` - ewaluator zapasowy,
- `ClaudeComplaintAgentTest` - pętla agentowa na zamockowanym kliencie SDK: dispatch narzędzi,
  odczyt decyzji, nieznane narzędzie, odmowa modelu, błąd API, limit obrotów,
- `ComplaintServiceTest` - ścieżki decyzyjne end-to-end na bazie H2,
- `ComplaintControllerTest` - warstwa REST, walidacja, kody błędów.

## Struktura

```
frontend/             panel React (Vite + Material UI)
src/main/java/com/example/complaints
├── agent/            ocena powodu: kontrakt, agent Claude, heurystyka zapasowa
│   └── tool/         narzędzia udostępniane modelowi
├── api/              kontrolery REST, DTO, obsługa błędów
├── config/           properties, wybór ewaluatora, dane demonstracyjne
├── domain/           encje JPA i enumy
├── repository/       Spring Data
└── service/          reguły automatyczne i orkiestracja decyzji
```
