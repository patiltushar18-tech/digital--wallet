# Digital Wallet and Ledger System

A wallet app built with Java, Spring Boot, MySQL and React.

## Features
- JWT login with BCrypt passwords and lockout after 5 failed attempts
- Double-entry ledger: every money movement has a matching debit and credit
- Idempotency keys to prevent duplicate payments
- Row locking to prevent overdrafts under concurrent requests
- Refunds as new reversing entries (history is never edited)
- Daily transfer limit, saved beneficiaries and QR payments
- Ledger integrity check to detect balance tampering

## Run locally
1. Create a MySQL database named `wallet`.
2. Put your password in `backend/wallet/src/main/resources/application-local.properties`:
   `spring.datasource.password=YOUR_PASSWORD`
3. Backend: `cd backend/wallet` then `mvn spring-boot:run -Dspring-boot.run.profiles=local`
4. Frontend: `cd frontend/wallet-ui`, then `npm install` and `npm run dev`
5. Open http://localhost:5173

## Tests
`mvn test -Dtest=ConcurrencyTest` checks parallel transfers, repeated idempotency keys and the daily limit.

## Demo limitations
Top-up creates test money. This project does not handle real payments.

## Screenshots
![Dashboard](screenshots/dashboard.png)
![Send Money](screenshots/send-money.png)
![QR Scanner](screenshots/qr-scanner.png)
![Receiver-Side-Dashboard](screenshots/receiver-side-dashboard.png)
![Refunded-Operation](screenshots/refunded-operation.png)
