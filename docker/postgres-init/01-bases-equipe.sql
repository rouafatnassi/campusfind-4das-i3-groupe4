-- Execute une seule fois, a la creation du conteneur PostgreSQL (volume vide).
-- Bases des autres microservices, dans le meme serveur que Study Community (port 5433).
CREATE DATABASE reservation_db OWNER community_app;
CREATE DATABASE lost_found_db OWNER community_app;
