# BillZiri — GST Invoice & Billing

Offline-first Android invoicing app for Indian freelancers and small shops. Kotlin, Jetpack Compose, Room.

## MVP
- Business profile (name, GSTIN, address, logo, bank/UPI details)
- Customers and items (HSN/SAC, rate, GST %)
- Invoice creation: CGST/SGST vs IGST chosen from state codes, discounts, round-off
- PDF generation, share via WhatsApp/email, print
- Simple sales summary (monthly, by customer)
- Local backup/restore (encrypted file)

## Monetization
- Free: limited invoices per month
- Pro: Rs 499-999/year via Play Billing (unlimited invoices, custom branding, backup)

## Validation before heavy build
Talk to 5-10 shop owners/freelancers about what they use today and what they would pay.

## Milestones
1. Project scaffold, data model, invoice calculation engine with tests
2. Invoice create/edit UI and PDF export
3. Customers/items, summary, backup
4. Play Billing, Play Store listing, closed testing

## Related projects (siblings in this directory)
- ../ziri-browser-android
- ../ziri-vault (KryptSafe)
