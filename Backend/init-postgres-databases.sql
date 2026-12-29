CREATE ROLE usermanagement LOGIN PASSWORD 'usermanagement_dev';
CREATE DATABASE usermanagement OWNER usermanagement;

CREATE ROLE community_app LOGIN PASSWORD 'community_dev';
CREATE DATABASE campusfind_community OWNER community_app;

CREATE ROLE expression_app LOGIN PASSWORD 'expression_dev';
CREATE DATABASE campusfind_expression OWNER expression_app;

CREATE ROLE reservation_app LOGIN PASSWORD 'reservation_dev';
CREATE DATABASE reservation_db OWNER reservation_app;

CREATE ROLE lost_found_app LOGIN PASSWORD 'lost_found_dev';
CREATE DATABASE lost_found_db OWNER lost_found_app;

CREATE ROLE issues_app LOGIN PASSWORD 'issues_dev';
CREATE DATABASE issues_db OWNER issues_app;
