USE ECommerceDB2;

---------------- ROLES ----------------
INSERT INTO Roles (RoleID, RoleName) VALUES
(1,'Admin'),
(2,'Seller'),
(3,'Customer');

---------------- USERS ----------------
INSERT INTO Users (RoleID, Name, Email, Password) VALUES
(3,'Mert Altintas','mert@mail.com','pass123'),      -- User_ID = 1
(3,'Cetin Hosaf','cetin@mail.com','pass123'),      -- User_ID = 2
(2,'Kaan Bostan','kaan@mail.com','pass123'),       -- User_ID = 3
(1,'Berkay Anahtarcı','berkay@mail.com','pass123');-- User_ID = 4

---------------- ISA ----------------
INSERT INTO Customer (Customer_ID, LoyaltyPoints) VALUES
(1, 0),
(2, 150); -- Existing customer with points

INSERT INTO Seller (Seller_ID, CompanyName) VALUES
(3,'KB Tech');

INSERT INTO Administrator (Admin_ID) VALUES
(4);

---------------- ADDRESS ----------------
INSERT INTO Address (User_ID, Street, City, PostalCode, AddressType) VALUES
(1,'Ataturk St','Balikesir','10100','Home'),
(2,'Cumhuriyet St','Samsun','55000','Dorm'),
(3,'Merkez St','Cankiri','18000','Office'),
(4,'Valilik St','Bayburt','69000','Office');

---------------- CATEGORY ----------------
INSERT INTO Category (Name, Description) VALUES
('Phone','Smart Phones'),
('PC','Laptop Computers'),
('Audio','Headphones and Speakers');

---------------- CATALOG ----------------
-- Rule: Single catalog per seller
INSERT INTO Catalog (Seller_ID) VALUES
(3);

---------------- PRODUCT ----------------
INSERT INTO Product
(Catalog_ID, CategoryID, Name, Description, Price, StockQuantity)
VALUES
(1,1,'iPhone 15','Apple Phone',50000.00,20),
(1,2,'Asus Rog','Gaming Laptop',42000.00,15),
(1,3,'AirPods Pro','Wireless Earbuds',7500.00,50);

---------------- ORDER ----------------
-- Rule: Linked to address. One seller per order.
-- Note: Order 1 is pending, Order 2 is confirmed/paid
INSERT INTO `Order`
(Customer_ID, Seller_ID, Shipping_Address_ID, Status)
VALUES
(1,3,1,'Pending'),
(2,3,2,'Confirmed');

---------------- ORDER ITEM ----------------
INSERT INTO Order_Item
(Order_ID, Product_ID, Quantity, Price)
VALUES
(1,1,1,50000.00), -- Mert ordered iPhone
(2,2,1,42000.00), -- Cetin ordered Asus
(2,3,2,7500.00);  -- Cetin also ordered 2 AirPods

---------------- PAYMENT ----------------
-- Payment for Cetin's order (Order 2)
INSERT INTO Payment
(Order_ID, Amount, Payment_Method, Status)
VALUES
(2,57000.00,'Credit Card','Completed');

---------------- SHIPMENT ----------------
-- Shipment for Cetin's order
INSERT INTO Shipment
(Order_ID, Admin_ID, Status, TrackingNumber)
VALUES
(2,4,'Shipped','TRK123456789');

---------------- REVIEW ----------------
-- Rule: Linked to OrderItem
INSERT INTO Review
(OrderItem_ID, Customer_ID, Rating, Comment)
VALUES
(2,2,5,'The laptop is amazing! Fast delivery.'),
(3,2,4,'Earbuds are great but the box was slightly damaged.');
