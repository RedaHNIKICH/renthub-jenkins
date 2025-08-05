-- Script pour ajouter la colonne reminderSent à la table maintenances
-- Cette colonne est nécessaire pour éviter l'envoi de doublons de rappels

-- Ajouter la colonne reminderSent
ALTER TABLE maintenances ADD COLUMN IF NOT EXISTS reminder_sent BOOLEAN NOT NULL DEFAULT FALSE;

-- Vérifier que la colonne a été ajoutée
SELECT column_name, data_type, is_nullable, column_default 
FROM information_schema.columns 
WHERE table_name = 'maintenances' 
AND column_name = 'reminder_sent';

-- Mettre à jour les entrées existantes (optionnel)
UPDATE maintenances SET reminder_sent = FALSE WHERE reminder_sent IS NULL; 