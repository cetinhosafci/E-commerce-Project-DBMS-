# E-Commerce Order Management System

## 🚀 Quick Start (For Teacher/Evaluator)
1. **Database Setup**:
   - Create a database named `ECommerceDB2` (or simply run the provided SQL scripts).
   - Run **[DDL.sql](DDL.sql)** to create tables.
   - Run **[DML.sql](DML.sql)** to populate sample data.
2. **Update Credentials** (Important!):
   - Open `DatabaseConnection.java`.
   - Update `USER` and `PASSWORD` to match your local MySQL configuration.
3. **Run the App**:
   - Double-click **`run.bat`** to automatically compile and launch the application.

---

## Detailed Setup Guide

### prerequisites
1. **MySQL Database**: Running on localhost:3306
2. **Java JDK**: Version 8 or higher
3. **MySQL Connector**: Included in folder (`mysql-connector-j-8.0.33.jar`)

### Manual Compilation & Run
If you prefer running via terminal:

**Compile:**
```bash
javac -cp ".;mysql-connector-j-8.0.33.jar" *.java
```

**Run:**
```bash
java -cp ".;mysql-connector-j-8.0.33.jar" MainApp
```

## Default Login Credentials

Based on the DML.sql sample data:

**Customer Account:**
- Email: mert@mail.com
- Password: pass123

**Seller Account:**
- Email: kaan@mail.com  
- Password: pass123

**Admin Account:**
- Email: berkay@mail.com
- Password: pass123

## Key Features

### Customer Features
✅ Browse products with category and seller filters
✅ View product details with customer reviews
✅ Add products to cart (single seller constraint enforced)
✅ Place orders with address selection
✅ Loyalty points system (earn & redeem)
✅ View order history
✅ Leave reviews (only for shipped orders)
✅ View SQL-based statistics

### Seller Features
✅ Manage product catalog (Add/Edit/Delete/Restock)
✅ View and manage orders
✅ Update order status
✅ View all customer reviews
✅ View SQL-based sales statistics

### Admin Features
✅ User management (CRUD for all user types)
✅ Category management (CRUD)
✅ Shipment oversight and status updates
✅ Payment validation before shipment updates
✅ System-wide SQL-based statistics

## Loyalty Points System

**How it works:**
- Earn 1 point for every $100 spent
- Redeem 100 points for 10% discount on next order
- Points are automatically awarded after payment completion
- Points can be redeemed during checkout

## Important Constraints

⚠️ **Single Seller Cart**: Customers can only have products from ONE seller in their pending order
⚠️ **Review Rule**: Reviews can only be submitted after order status is "shipped"
⚠️ **Shipment Rule**: Admin can only update shipment status if payment is completed

## Troubleshooting

**Connection Error:**
- Verify MySQL is running
- Check database name, username, and password in DatabaseConnection.java
- Ensure JDBC driver is in classpath

**Compilation Error:**
- Make sure all .java files are in the same directory (no packages)
- Verify JDBC driver path in classpath

**Runtime Error:**
- Check that database schema is created properly
- Run ADD_LOYALTY_POINTS.sql if you get LoyaltyPoints column error
