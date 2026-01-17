@echo off
REM Simple batch script to add LoyaltyPoints column
REM This will work if mysql is in your PATH or you can provide the full path

echo Updating database schema...
echo Please enter your MySQL root password when prompted.
echo.

mysql -u root -p -e "USE ECommerceDB2; ALTER TABLE Customer ADD COLUMN LoyaltyPoints INT DEFAULT 0; UPDATE Customer SET LoyaltyPoints = 0 WHERE LoyaltyPoints IS NULL; SELECT 'LoyaltyPoints column added successfully!' as Status;"

pause
