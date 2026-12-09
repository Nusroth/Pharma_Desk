# PharmaDesk

**PharmaDesk** is a Pharmacy Management System: a Java Swing desktop application for a pharmacy, made for a Java course. It manages medicines and sales, and it saves everything in text files.

![Medicines](docs/screenshots/medicines.png)

## Features

- **Login** with two roles. The admin can add, update and delete medicines. The pharmacist can only view medicines and sell. Passwords are saved as SHA-256 hashes, not as plain text.
- **Medicines:** add, update, delete and search by name or company. You can filter by category, or show only medicines that are low, out of stock or expired. Each medicine's status is shown in colour.
- **Sell:** add medicines to a cart and pay by Cash, bKash, Nagad or Card. Cash shows the change, bKash and Nagad need an 11-digit number, and a card needs its last 4 digits. After the sale, stock goes down and a receipt is saved as a text file.
- **Find by Symptom:** pick the customer's problem (Fever, Allergy, Gastric and so on) to see the medicines for it. Antibiotics and heart and diabetes medicines show a prescription warning.
- **Sales History:** see all sales and today's total, and open the receipt of any sale.
- **Live clock** and a **stock alert bar** at the bottom. Both are updated by background threads.

| | |
|---|---|
| ![Sell](docs/screenshots/sell.png) | ![Find by Symptom](docs/screenshots/symptom.png) |
| ![Login](docs/screenshots/login.png) | |

## How to run

**NetBeans:** File → Open Project → select this folder → Run (F6).

**Command line (Linux / macOS):**

```bash
javac -d build/classes $(find src -name "*.java")
java -cp build/classes pharmacy.Main
```

**Command line (Windows):**

```bat
dir /s /b src\*.java > sources.txt
javac -d build\classes @sources.txt
java -cp build\classes pharmacy.Main
```

**Or the built jar:** in NetBeans choose Clean and Build, then run `java -jar dist/PharmaDesk.jar`.

Login with `admin` / `admin123` or `pharmacist` / `pharma123`.

On the first run a `data` folder is created with 16 sample medicines. Delete this folder to start again.

## Java topics used

| Topic | Where in the code |
|---|---|
| **switch** | `Category.label()`, `Category.needsPrescription()`, `PaymentMethod.referenceLabel()`, `Role.canEditMedicines()`, `Pharmacy.checkPayment()`, the receipt in `Pharmacy.receiptText()`, `StockAlertThread.buildMessage()`, the status colours in `Style.colourStatusColumn()` and the tabs in `MainFrame.refreshTab()` |
| **File handling** | `FileStore` reads files with `BufferedReader` and writes them with `BufferedWriter`. Data is in `medicines.txt`, `users.txt` and `sales.txt`, and every sale writes a receipt file with `PrintWriter`. |
| **Threads** | `ClockThread` and `StockAlertThread` both extend `Thread`, use `sleep()` and stop with `interrupt()`. Screen updates go through `SwingUtilities.invokeLater`. `synchronized` methods in `Pharmacy` and `FileStore` stop two sales from selling the same stock twice. |
| **Generics** | `FileStore<T extends Identifiable<K>, K>` is one class used for `Medicine`, `User` and `Sale`. The generic method `FileStore.filter()` works on any list, and the `Identifiable<K>` interface is generic too. |
| **OOP** | Classes and objects, encapsulation, an interface (`Identifiable`), inheritance (the panels extend `JPanel` and the threads extend `Thread`), enums with methods, a nested class (`Sale.Item`) and a custom exception (`PharmacyException`). |
| **Collections and lambdas** | `ArrayList`, `LinkedHashMap` for the cart, `Comparator`, `Predicate`, `Function` and method references. |

## Project structure

```
src/pharmacy/
├── Main.java                  starts the program
├── model/                     Medicine, Category, StockStatus, User, Role, Sale, PaymentMethod, Identifiable
├── data/FileStore.java        generic class that saves objects to a text file
├── service/
│   ├── Pharmacy.java          all the rules: login, medicines, selling, receipts
│   ├── PharmacyException.java
│   └── StockAlertThread.java  background stock check
└── ui/                        LoginFrame, MainFrame, MedicinePanel, SellPanel,
                               SymptomPanel, HistoryPanel, ClockThread, Style
test/pharmacy/SelfTest.java    tests every feature (45 checks)
```

## Data files

```
data/medicines.txt   id,name,company,category,strength,price,quantity,expiry
data/users.txt       username,passwordHash,role
data/sales.txt       invoice,time,customer,seller,payment,reference|item:price:qty|...
data/receipts/       invoice-1.txt, invoice-2.txt, ...
```

## Testing

`test/pharmacy/SelfTest.java` checks every feature without opening a window: login, adding, updating and deleting medicines, input checks, selling, all payment methods, receipts, saving and reloading the files, the stock alert thread, and 6 threads selling at the same time. In NetBeans, right-click the file and choose **Run File**. The result should be `45 passed, 0 failed`.
