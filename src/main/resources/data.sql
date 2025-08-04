-- Données de test pour la base de données Renthub

-- Insertion de véhicules de test
INSERT INTO vehicles (id, plate_number, brand, model, type, daily_rental_price, status) 
VALUES 
(1, 'ABC-123', 'Renault', 2020, 'SEDAN', 150, 'AVAILABLE'),
(2, 'DEF-456', 'Peugeot', 2021, 'SEDAN', 140, 'AVAILABLE'),
(3, 'GHI-789', 'Dacia', 2019, 'SEDAN', 120, 'AVAILABLE'),
(4, 'JKL-012', 'Volkswagen', 2022, 'SEDAN', 180, 'AVAILABLE')
ON CONFLICT (id) DO NOTHING;

-- Insertion de prestataires de test
INSERT INTO providers (id, name, address, email, phone) 
VALUES 
(1, 'Garage Atlas', '123 Rue Mohammed V, Casablanca', 'contact@garage-atlas.ma', '+212661234567'),
(2, 'Auto Service Plus', '456 Avenue Hassan II, Rabat', 'info@autoservice-plus.ma', '+212661234568'),
(3, 'Mécanique Express', '789 Boulevard Mohammed VI, Marrakech', 'contact@mecanique-express.ma', '+212661234569'),
(4, 'Garage Central', '321 Rue Ibn Khaldoun, Fès', 'info@garage-central.ma', '+212661234570')
ON CONFLICT (id) DO NOTHING;

-- Insertion de maintenances de test
INSERT INTO maintenances (id, name, description, total_amount, status, scheduled_date, estimated_end_date) 
VALUES 
(1, 'Révision annuelle flotte', 'Révision complète de la flotte de véhicules', 1500.00, 'SCHEDULED', '2024-01-15 09:00:00', '2024-01-20 17:00:00'),
(2, 'Changement de pneus', 'Remplacement des pneus usés', 2500.00, 'IN_PROGRESS', '2024-01-10 08:00:00', '2024-01-25 16:00:00'),
(3, 'Maintenance préventive', 'Maintenance préventive des véhicules', 800.00, 'COMPLETED', '2024-01-05 10:00:00', '2024-01-08 15:00:00'),
(4, 'Réparation moteur', 'Réparation du moteur défaillant', 3000.00, 'CANCELLED', '2024-01-20 09:00:00', '2024-01-30 17:00:00')
ON CONFLICT (id) DO NOTHING;

-- Association des véhicules aux maintenances
INSERT INTO maintenance_vehicles (maintenance_id, vehicle_id) 
VALUES 
(1, 1), (1, 2), (1, 3),
(2, 4),
(3, 1), (3, 2),
(4, 3)
ON CONFLICT DO NOTHING;

-- Association des prestataires aux maintenances
INSERT INTO maintenance_providers (maintenance_id, provider_id) 
VALUES 
(1, 1),
(2, 2), (2, 3), (2, 4),
(3, 1), (3, 2),
(4, 3)
ON CONFLICT DO NOTHING; 