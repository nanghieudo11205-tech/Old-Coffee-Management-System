BACKUP DATABASE [QLCafe]
TO DISK = 'C:\Backup\QLCafe.bak'
WITH
    FORMAT,
    INIT,
    NAME = 'Coffee Management Full Backup',
    STATS = 10;