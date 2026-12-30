-- Execute une seule fois, a la creation du conteneur PostgreSQL (volume vide).
-- Une base par microservice, dans le meme serveur PostgreSQL que Study Community.
CREATE DATABASE reservation_db OWNER community_app;
CREATE DATABASE lost_found_db OWNER community_app;
CREATE DATABASE issues_db OWNER community_app;

CREATE ROLE expression_app LOGIN PASSWORD 'expression_dev';
CREATE DATABASE campusfind_expression OWNER expression_app;
