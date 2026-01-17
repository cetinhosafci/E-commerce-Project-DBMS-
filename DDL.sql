CREATE DATABASE IF NOT EXISTS ECommerceDB2;
USE ECommerceDB2;

-- ========================================================
-- 1. USERS & ROLES
-- ========================================================

CREATE TABLE Roles (
    RoleID INT PRIMARY KEY,
    RoleName VARCHAR(20) NOT NULL UNIQUE
);

CREATE TABLE Users (
    User_ID INT AUTO_INCREMENT PRIMARY KEY,
    RoleID INT NOT NULL,
    Name VARCHAR(50) NOT NULL,
    Email VARCHAR(100) NOT NULL UNIQUE,
    Password VARCHAR(100) NOT NULL,
    FOREIGN KEY (RoleID) REFERENCES Roles(RoleID)
        ON DELETE RESTRICT
);

-- ========================================================
-- 2. SPECIFIC USER TYPES (ISA Hierarchy)
-- ========================================================

CREATE TABLE Customer (
    Customer_ID INT PRIMARY KEY,
    LoyaltyPoints INT DEFAULT 0,
    FOREIGN KEY (Customer_ID) REFERENCES Users(User_ID)
        ON DELETE CASCADE
);

CREATE TABLE Seller (
    Seller_ID INT PRIMARY KEY,
    CompanyName VARCHAR(100) UNIQUE,
    FOREIGN KEY (Seller_ID) REFERENCES Users(User_ID)
        ON DELETE CASCADE
);

CREATE TABLE Administrator (
    Admin_ID INT PRIMARY KEY,
    FOREIGN KEY (Admin_ID) REFERENCES Users(User_ID)
        ON DELETE CASCADE
);

-- ========================================================
-- 3. ADDRESSES
-- Rule: A user may have multiple addresses.
-- ========================================================

CREATE TABLE Address (
    Address_ID INT AUTO_INCREMENT PRIMARY KEY,
    User_ID INT NOT NULL,
    Street VARCHAR(100),
    City VARCHAR(50),
    PostalCode VARCHAR(10),
    AddressType ENUM('Home','Work','Office','Dorm','Other') NOT NULL,
    FOREIGN KEY (User_ID) REFERENCES Users(User_ID)
        ON DELETE CASCADE
);

-- ========================================================
-- 4. PRODUCTS & CATEGORIES
-- Rule: Each product must belong to exactly one category.
-- ========================================================

CREATE TABLE Category (
    CategoryID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(50) NOT NULL UNIQUE,
    Description TEXT
);

-- Rule: Each seller must have exactly one catalog.
-- Enforced by UNIQUE(Seller_ID).
CREATE TABLE Catalog (
    Catalog_ID INT AUTO_INCREMENT PRIMARY KEY,
    Seller_ID INT NOT NULL UNIQUE,
    FOREIGN KEY (Seller_ID) REFERENCES Seller(Seller_ID)
        ON DELETE CASCADE
);

CREATE TABLE Product (
    Product_ID INT AUTO_INCREMENT PRIMARY KEY,
    Catalog_ID INT NOT NULL,
    CategoryID INT NOT NULL,
    Name VARCHAR(100) NOT NULL,
    Description TEXT,
    Price DECIMAL(10,2) CHECK (Price >= 0),
    StockQuantity INT CHECK (StockQuantity >= 0),
    FOREIGN KEY (Catalog_ID) REFERENCES Catalog(Catalog_ID)
        ON DELETE CASCADE,
    FOREIGN KEY (CategoryID) REFERENCES Category(CategoryID)
        ON DELETE RESTRICT
);

-- ========================================================
-- 5. ORDERS
-- Rule: One-Seller-Per-Order (all items from same seller).
-- Rule: Must reference customer_id.
-- Rule: Must be associated with exactly one address.
-- ========================================================

CREATE TABLE `Order` (
    Order_ID INT AUTO_INCREMENT PRIMARY KEY,
    Customer_ID INT NOT NULL,
    Seller_ID INT NOT NULL,
    Shipping_Address_ID INT NOT NULL,
    OrderDate DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    -- Statuses: Pending, Confirmed, Cancelled + Lifecycle states
    Status ENUM('Pending','Confirmed','Processing','Shipped','Delivered','Cancelled','Returned')
        DEFAULT 'Pending',
    FOREIGN KEY (Customer_ID) REFERENCES Customer(Customer_ID)
        ON DELETE CASCADE,
    FOREIGN KEY (Seller_ID) REFERENCES Seller(Seller_ID)
        ON DELETE CASCADE,
    FOREIGN KEY (Shipping_Address_ID) REFERENCES Address(Address_ID)
        ON DELETE CASCADE
);

CREATE TABLE Order_Item (
    OrderItem_ID INT AUTO_INCREMENT PRIMARY KEY,
    Order_ID INT NOT NULL,
    Product_ID INT NOT NULL,
    Quantity INT CHECK (Quantity > 0),
    Price DECIMAL(10,2), -- Historical price at purchase
    UNIQUE (Order_ID, Product_ID),
    FOREIGN KEY (Order_ID) REFERENCES `Order`(Order_ID)
        ON DELETE CASCADE,
    FOREIGN KEY (Product_ID) REFERENCES Product(Product_ID)
        ON DELETE CASCADE
);

-- ========================================================
-- 6. PAYMENTS & SHIPMENTS
-- Rule: Orders must reference payment_id (Implemented via Relationship).
-- ========================================================

CREATE TABLE Payment (
    Payment_ID INT AUTO_INCREMENT PRIMARY KEY,
    Order_ID INT NOT NULL UNIQUE,
    Amount DECIMAL(10,2) CHECK (Amount > 0),
    PaymentDate DATETIME DEFAULT CURRENT_TIMESTAMP,
    Payment_Method ENUM('Credit Card','Debit Card','Bank Transfer','Wallet','Cash'),
    -- Statuses: Pending, Completed, Refunded + Failed
    Status ENUM('Pending','Completed','Failed','Refunded') DEFAULT 'Pending',
    FOREIGN KEY (Order_ID) REFERENCES `Order`(Order_ID)
        ON DELETE CASCADE
);

-- Rule: Shipments linked to order_id.
-- Rule: Statuses (Preparing, On the way/In Transit, Delivered)
CREATE TABLE Shipment (
    Shipment_ID INT AUTO_INCREMENT PRIMARY KEY,
    Order_ID INT NOT NULL UNIQUE,
    Admin_ID INT NOT NULL,
    -- Status includes 'Processing' as requested + lifecycle
    Status ENUM('Preparing','Processing','Shipped','In Transit','Delivered','Returned')
        DEFAULT 'Preparing',
    TrackingNumber VARCHAR(50) UNIQUE,
    ShipmentDate DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (Order_ID) REFERENCES `Order`(Order_ID)
        ON DELETE CASCADE,
    FOREIGN KEY (Admin_ID) REFERENCES Administrator(Admin_ID)
        ON DELETE RESTRICT
);

-- ========================================================
-- 7. REVIEWS
-- Rule: Linked to specific order_item_id and customer_id.
-- ========================================================

CREATE TABLE Review (
    Review_ID INT AUTO_INCREMENT PRIMARY KEY,
    OrderItem_ID INT NOT NULL UNIQUE,
    Customer_ID INT NOT NULL,
    Rating INT CHECK (Rating BETWEEN 1 AND 5),
    Comment TEXT,
    ReviewDate DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (OrderItem_ID) REFERENCES Order_Item(OrderItem_ID)
        ON DELETE CASCADE,
    FOREIGN KEY (Customer_ID) REFERENCES Customer(Customer_ID)
        ON DELETE CASCADE
);

-- ========================================================
-- 8. ANALYTICS VIEWS
-- ========================================================

-- View to see total order amount (Aggregation)
CREATE VIEW Order_Totals AS
SELECT 
    oi.Order_ID, 
    SUM(oi.Quantity * oi.Price) as Total_Amount
FROM Order_Item oi
GROUP BY oi.Order_ID;

-- View for Seller Visibility (JOINs)
CREATE VIEW Seller_Order_Visibility AS
SELECT 
    s.CompanyName,
    o.Order_ID,
    o.OrderDate,
    p.Payment_ID,
    p.Amount as Total_Payment,
    p.Payment_Method,
    oi.Product_ID,
    prd.Name as Product_Name,
    oi.Quantity,
    oi.Price as Unit_Price,
    (oi.Quantity * oi.Price) as Item_Subtotal
FROM `Order` o
JOIN Seller s ON o.Seller_ID = s.Seller_ID
JOIN Payment p ON o.Order_ID = p.Order_ID
JOIN Order_Item oi ON o.Order_ID = oi.Order_ID
JOIN Product prd ON oi.Product_ID = prd.Product_ID;

-- View for Customer Order History
CREATE VIEW Customer_Order_History AS
SELECT 
    c.Customer_ID,
    u.Name as Customer_Name,
    o.Order_ID,
    o.OrderDate,
    o.Status as Order_Status,
    prd.Name as Product_Name,
    oi.Quantity,
    oi.Price as Purchase_Price,
    o.Seller_ID
FROM `Order` o
JOIN Customer c ON o.Customer_ID = c.Customer_ID
JOIN Users u ON c.Customer_ID = u.User_ID
JOIN Order_Item oi ON o.Order_ID = oi.Order_ID
JOIN Product prd ON oi.Product_ID = prd.Product_ID;
