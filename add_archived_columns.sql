-- Script SQL pour ajouter les colonnes manquantes aux tables individuals et legal_entities
-- Ces colonnes sont nécessaires car les entités héritent de Client qui a ces colonnes

ALTER TABLE individuals ADD COLUMN IF NOT EXISTS archived BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE individuals ADD COLUMN IF NOT EXISTS archived_at TIMESTAMP 
ALTER TABLE legal_entities ADD COLUMN IF NOT EXISTS archived BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE legal_entities ADD COLUMN IF NOT EXISTS archived_at TIMESTAMP;

SELECT column_name, data_type, is_nullable, column_default 
FROM information_schema.columns 
WHERE table_name IN ('individuals', 'legal_entities') 
AND column_name IN ('archived', 'archived_at')
ORDER BY table_name, column_name; 