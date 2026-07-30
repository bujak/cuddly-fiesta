# Panel reklamacji - frontend

Interfejs do backendu rozpatrywania reklamacji (Spring Boot, katalog nadrzędny).

**Stack:** React 19, Vite 8, Material UI 9.

## Uruchomienie

Backend musi działać na porcie 8080 (`mvn spring-boot:run` w katalogu głównym repo):

```bash
npm install
npm run dev
```

Aplikacja: <http://localhost:5173>. Dev server proxuje `/api` na `http://localhost:8080`
(`vite.config.js`), więc nie trzeba konfigurować CORS ani adresu backendu.

Pozostałe komendy: `npm run build`, `npm run preview`, `npm run lint`.

## Ekrany

| Element | Plik | Opis |
|---|---|---|
| Formularz zgłoszenia | `components/ComplaintForm.jsx` | wybór zamówienia (podpowiada kwotę i datę), kwota, data zakupu, powód |
| Lista reklamacji | `components/ComplaintList.jsx` | tabela ze statusem i źródłem decyzji, filtr po statusie |
| Panel pracownika | `components/ComplaintDetailsDialog.jsx` | szczegóły, ślad decyzyjny agenta oraz formularz akceptacji/odrzucenia |

Reklamacja skierowana do weryfikacji otwiera panel pracownika od razu po zgłoszeniu -
to najkrótsza droga do pokazania pełnej ścieżki: zgłoszenie → ocena agenta → decyzja człowieka.

## Struktura

```
src/
├── api/client.js       wywołania REST + odczyt komunikatów błędów (ProblemDetail)
├── components/         formularz, lista, dialog szczegółów, chipy statusów
├── constants.js        etykiety statusów, formatowanie kwot i dat
├── theme.js            motyw MUI
└── App.jsx             układ strony, stan reklamacji, powiadomienia
```
