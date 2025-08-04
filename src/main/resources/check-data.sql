-- Script pour vérifier les données dans les tables

-- Vérifier les utilisateurs
SELECT '=== USERS ===' as info;
SELECT id, keycloak_id, email, first_name, last_name FROM user_renthub;

-- Vérifier les clients
SELECT '=== CLIENTS ===' as info;
SELECT id, legal_status, first_name, last_name, company_name FROM clients WHERE archived = false;

-- Compter les enregistrements
SELECT '=== COUNTS ===' as info;
SELECT 'Users' as table_name, COUNT(*) as count FROM user_renthub
UNION ALL
SELECT 'Clients', COUNT(*) FROM clients WHERE archived = false; 