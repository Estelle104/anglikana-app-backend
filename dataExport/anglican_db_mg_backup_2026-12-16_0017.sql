--
-- PostgreSQL database dump
--

\restrict AdqMrB9Oifd84JZlZpIL5c7e6rShcg5ilquiRWTSP9y397KCb4wjwdioPRmhBNP

-- Dumped from database version 16.15
-- Dumped by pg_dump version 16.15

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.utilisateur DROP CONSTRAINT IF EXISTS fk_utilisateur_clerge;
ALTER TABLE IF EXISTS ONLY public.ressource DROP CONSTRAINT IF EXISTS fk_ressource_type;
ALTER TABLE IF EXISTS ONLY public.ressource DROP CONSTRAINT IF EXISTS fk_ressource_responsable;
ALTER TABLE IF EXISTS ONLY public.ressource DROP CONSTRAINT IF EXISTS fk_ressource_eglise;
ALTER TABLE IF EXISTS ONLY public.region DROP CONSTRAINT IF EXISTS fk_region_responsable;
ALTER TABLE IF EXISTS ONLY public.region DROP CONSTRAINT IF EXISTS fk_region_diocese;
ALTER TABLE IF EXISTS ONLY public.paroisse DROP CONSTRAINT IF EXISTS fk_paroisse_responsable;
ALTER TABLE IF EXISTS ONLY public.paroisse DROP CONSTRAINT IF EXISTS fk_paroisse_district;
ALTER TABLE IF EXISTS ONLY public.import_job DROP CONSTRAINT IF EXISTS fk_import_job_utilisateur;
ALTER TABLE IF EXISTS ONLY public.import_fichier DROP CONSTRAINT IF EXISTS fk_import_fichier_job;
ALTER TABLE IF EXISTS ONLY public.import_erreur DROP CONSTRAINT IF EXISTS fk_import_erreur_job;
ALTER TABLE IF EXISTS ONLY public.horaire_culte DROP CONSTRAINT IF EXISTS fk_horaire_eglise;
ALTER TABLE IF EXISTS ONLY public.eglise DROP CONSTRAINT IF EXISTS fk_eglise_responsable;
ALTER TABLE IF EXISTS ONLY public.eglise DROP CONSTRAINT IF EXISTS fk_eglise_paroisse;
ALTER TABLE IF EXISTS ONLY public.district DROP CONSTRAINT IF EXISTS fk_district_responsable;
ALTER TABLE IF EXISTS ONLY public.district DROP CONSTRAINT IF EXISTS fk_district_region;
ALTER TABLE IF EXISTS ONLY public.diocese DROP CONSTRAINT IF EXISTS fk_diocese_responsable;
ALTER TABLE IF EXISTS ONLY public.contribution DROP CONSTRAINT IF EXISTS fk_contribution_validateur;
ALTER TABLE IF EXISTS ONLY public.contribution DROP CONSTRAINT IF EXISTS fk_contribution_utilisateur;
ALTER TABLE IF EXISTS ONLY public.clerge DROP CONSTRAINT IF EXISTS fk_clerge_role;
DROP INDEX IF EXISTS public.uk_import_job_actif;
DROP INDEX IF EXISTS public.idx_ressource_responsable_actif;
DROP INDEX IF EXISTS public.idx_ressource_eglise;
DROP INDEX IF EXISTS public.idx_region_responsable_actif;
DROP INDEX IF EXISTS public.idx_region_diocese;
DROP INDEX IF EXISTS public.idx_region_carte_qgis;
DROP INDEX IF EXISTS public.idx_photo_entite;
DROP INDEX IF EXISTS public.idx_paroisse_responsable_actif;
DROP INDEX IF EXISTS public.idx_paroisse_district;
DROP INDEX IF EXISTS public.idx_paroisse_carte_qgis;
DROP INDEX IF EXISTS public.idx_import_job_date_creation;
DROP INDEX IF EXISTS public.idx_import_fichier_job;
DROP INDEX IF EXISTS public.idx_import_erreur_job;
DROP INDEX IF EXISTS public.idx_eglise_responsable_actif;
DROP INDEX IF EXISTS public.idx_eglise_paroisse;
DROP INDEX IF EXISTS public.idx_eglise_localisation;
DROP INDEX IF EXISTS public.idx_district_responsable_actif;
DROP INDEX IF EXISTS public.idx_district_region;
DROP INDEX IF EXISTS public.idx_district_carte_qgis;
DROP INDEX IF EXISTS public.idx_diocese_responsable_actif;
DROP INDEX IF EXISTS public.idx_diocese_carte_qgis;
DROP INDEX IF EXISTS public.idx_contribution_entite;
ALTER TABLE IF EXISTS ONLY public.utilisateur DROP CONSTRAINT IF EXISTS utilisateur_pkey;
ALTER TABLE IF EXISTS ONLY public.utilisateur DROP CONSTRAINT IF EXISTS utilisateur_nom_utilisateur_key;
ALTER TABLE IF EXISTS ONLY public.utilisateur DROP CONSTRAINT IF EXISTS utilisateur_clerge_id_key;
ALTER TABLE IF EXISTS ONLY public.role DROP CONSTRAINT IF EXISTS uk_role_niveau;
ALTER TABLE IF EXISTS ONLY public.import_erreur DROP CONSTRAINT IF EXISTS uk_import_erreur;
ALTER TABLE IF EXISTS ONLY public.type_ressource DROP CONSTRAINT IF EXISTS type_ressource_pkey;
ALTER TABLE IF EXISTS ONLY public.role DROP CONSTRAINT IF EXISTS role_pkey;
ALTER TABLE IF EXISTS ONLY public.ressource DROP CONSTRAINT IF EXISTS ressource_pkey;
ALTER TABLE IF EXISTS ONLY public.region DROP CONSTRAINT IF EXISTS region_pkey;
ALTER TABLE IF EXISTS ONLY public.photo DROP CONSTRAINT IF EXISTS photo_pkey;
ALTER TABLE IF EXISTS ONLY public.paroisse DROP CONSTRAINT IF EXISTS paroisse_pkey;
ALTER TABLE IF EXISTS ONLY public.import_job DROP CONSTRAINT IF EXISTS import_job_pkey;
ALTER TABLE IF EXISTS ONLY public.import_fichier DROP CONSTRAINT IF EXISTS import_fichier_pkey;
ALTER TABLE IF EXISTS ONLY public.import_erreur DROP CONSTRAINT IF EXISTS import_erreur_pkey;
ALTER TABLE IF EXISTS ONLY public.horaire_culte DROP CONSTRAINT IF EXISTS horaire_culte_pkey;
ALTER TABLE IF EXISTS ONLY public.eglise DROP CONSTRAINT IF EXISTS eglise_pkey;
ALTER TABLE IF EXISTS ONLY public.district DROP CONSTRAINT IF EXISTS district_pkey;
ALTER TABLE IF EXISTS ONLY public.diocese DROP CONSTRAINT IF EXISTS diocese_pkey;
ALTER TABLE IF EXISTS ONLY public.contribution DROP CONSTRAINT IF EXISTS contribution_pkey;
ALTER TABLE IF EXISTS ONLY public.clerge DROP CONSTRAINT IF EXISTS clerge_pkey;
ALTER TABLE IF EXISTS public.utilisateur ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.type_ressource ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.role ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.ressource ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.region ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.photo ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.paroisse ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.import_job ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.import_fichier ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.import_erreur ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.horaire_culte ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.eglise ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.district ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.diocese ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.contribution ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.clerge ALTER COLUMN id DROP DEFAULT;
DROP SEQUENCE IF EXISTS public.utilisateur_id_seq;
DROP TABLE IF EXISTS public.utilisateur;
DROP SEQUENCE IF EXISTS public.type_ressource_id_seq;
DROP TABLE IF EXISTS public.type_ressource;
DROP SEQUENCE IF EXISTS public.role_id_seq;
DROP TABLE IF EXISTS public.role;
DROP SEQUENCE IF EXISTS public.ressource_id_seq;
DROP TABLE IF EXISTS public.ressource;
DROP SEQUENCE IF EXISTS public.region_id_seq;
DROP TABLE IF EXISTS public.region;
DROP SEQUENCE IF EXISTS public.photo_id_seq;
DROP TABLE IF EXISTS public.photo;
DROP SEQUENCE IF EXISTS public.paroisse_id_seq;
DROP TABLE IF EXISTS public.paroisse;
DROP SEQUENCE IF EXISTS public.import_job_id_seq;
DROP TABLE IF EXISTS public.import_job;
DROP SEQUENCE IF EXISTS public.import_fichier_id_seq;
DROP TABLE IF EXISTS public.import_fichier;
DROP SEQUENCE IF EXISTS public.import_erreur_id_seq;
DROP TABLE IF EXISTS public.import_erreur;
DROP SEQUENCE IF EXISTS public.horaire_culte_id_seq;
DROP TABLE IF EXISTS public.horaire_culte;
DROP SEQUENCE IF EXISTS public.eglise_id_seq;
DROP TABLE IF EXISTS public.eglise;
DROP SEQUENCE IF EXISTS public.district_id_seq;
DROP TABLE IF EXISTS public.district;
DROP SEQUENCE IF EXISTS public.diocese_id_seq;
DROP TABLE IF EXISTS public.diocese;
DROP SEQUENCE IF EXISTS public.contribution_id_seq;
DROP TABLE IF EXISTS public.contribution;
DROP SEQUENCE IF EXISTS public.clerge_id_seq;
DROP TABLE IF EXISTS public.clerge;
DROP EXTENSION IF EXISTS unaccent;
DROP EXTENSION IF EXISTS postgis_topology;
DROP EXTENSION IF EXISTS postgis_tiger_geocoder;
DROP EXTENSION IF EXISTS postgis;
DROP EXTENSION IF EXISTS fuzzystrmatch;
DROP SCHEMA IF EXISTS topology;
DROP SCHEMA IF EXISTS tiger;
--
-- Name: tiger; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA tiger;


--
-- Name: topology; Type: SCHEMA; Schema: -; Owner: -
--

CREATE SCHEMA topology;


--
-- Name: SCHEMA topology; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON SCHEMA topology IS 'PostGIS Topology schema';


--
-- Name: fuzzystrmatch; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS fuzzystrmatch WITH SCHEMA public;


--
-- Name: EXTENSION fuzzystrmatch; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION fuzzystrmatch IS 'determine similarities and distance between strings';


--
-- Name: postgis; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS postgis WITH SCHEMA public;


--
-- Name: EXTENSION postgis; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION postgis IS 'PostGIS geometry and geography spatial types and functions';


--
-- Name: postgis_tiger_geocoder; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS postgis_tiger_geocoder WITH SCHEMA tiger;


--
-- Name: EXTENSION postgis_tiger_geocoder; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION postgis_tiger_geocoder IS 'PostGIS tiger geocoder and reverse geocoder';


--
-- Name: postgis_topology; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS postgis_topology WITH SCHEMA topology;


--
-- Name: EXTENSION postgis_topology; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION postgis_topology IS 'PostGIS topology spatial types and functions';


--
-- Name: unaccent; Type: EXTENSION; Schema: -; Owner: -
--

CREATE EXTENSION IF NOT EXISTS unaccent WITH SCHEMA public;


--
-- Name: EXTENSION unaccent; Type: COMMENT; Schema: -; Owner: -
--

COMMENT ON EXTENSION unaccent IS 'text search dictionary that removes accents';


SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: clerge; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.clerge (
    id integer NOT NULL,
    nom character varying(100) NOT NULL,
    prenom character varying(100),
    date_naissance date,
    hierarchie character varying(100),
    telephone character varying(30),
    email character varying(150),
    role_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_clerge_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: clerge_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.clerge_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: clerge_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.clerge_id_seq OWNED BY public.clerge.id;


--
-- Name: contribution; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.contribution (
    id integer NOT NULL,
    type_entite character varying(50) NOT NULL,
    entite_id integer NOT NULL,
    action character varying(50),
    date_contribution timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    statut character varying(50),
    commentaire text,
    date_validation timestamp without time zone,
    utilisateur_id integer NOT NULL,
    validateur_id integer
);


--
-- Name: contribution_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.contribution_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: contribution_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.contribution_id_seq OWNED BY public.contribution.id;


--
-- Name: diocese; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.diocese (
    id integer NOT NULL,
    nom character varying(150) NOT NULL,
    carte_qgis public.geometry(Polygon,4326),
    presentation text,
    coordonnees character varying(100),
    responsable_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_diocese_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: diocese_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.diocese_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: diocese_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.diocese_id_seq OWNED BY public.diocese.id;


--
-- Name: district; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.district (
    id integer NOT NULL,
    nom character varying(150) NOT NULL,
    carte_qgis public.geometry(Polygon,4326),
    region_id integer NOT NULL,
    responsable_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_district_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: district_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.district_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: district_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.district_id_seq OWNED BY public.district.id;


--
-- Name: eglise; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.eglise (
    id integer NOT NULL,
    nom character varying(150) NOT NULL,
    adresse character varying(255),
    localisation public.geometry(Point,4326),
    historique text,
    lien_facebook character varying(255),
    paroisse_id integer NOT NULL,
    responsable_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_eglise_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: eglise_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.eglise_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: eglise_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.eglise_id_seq OWNED BY public.eglise.id;


--
-- Name: horaire_culte; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.horaire_culte (
    id integer NOT NULL,
    jour character varying(20),
    libelle character varying(150),
    debut time without time zone,
    fin time without time zone,
    eglise_id integer NOT NULL
);


--
-- Name: horaire_culte_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.horaire_culte_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: horaire_culte_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.horaire_culte_id_seq OWNED BY public.horaire_culte.id;


--
-- Name: import_erreur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.import_erreur (
    id integer NOT NULL,
    job_id integer NOT NULL,
    nom_fichier character varying(255) NOT NULL,
    table_cible character varying(50),
    colonne character varying(100),
    description character varying(500) NOT NULL,
    lignes text,
    occurrences integer NOT NULL
);


--
-- Name: import_erreur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.import_erreur_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: import_erreur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.import_erreur_id_seq OWNED BY public.import_erreur.id;


--
-- Name: import_fichier; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.import_fichier (
    id integer NOT NULL,
    job_id integer NOT NULL,
    nom_fichier character varying(255) NOT NULL,
    table_cible character varying(50),
    ordre integer,
    lignes_lues integer DEFAULT 0 NOT NULL,
    lignes_creees integer DEFAULT 0 NOT NULL
);


--
-- Name: import_fichier_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.import_fichier_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: import_fichier_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.import_fichier_id_seq OWNED BY public.import_fichier.id;


--
-- Name: import_job; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.import_job (
    id integer NOT NULL,
    statut character varying(20) DEFAULT 'EN_ATTENTE'::character varying NOT NULL,
    simulation boolean DEFAULT false NOT NULL,
    utilisateur_id integer NOT NULL,
    date_creation timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    date_debut timestamp without time zone,
    date_fin timestamp without time zone,
    lignes_lues integer DEFAULT 0 NOT NULL,
    lignes_creees integer DEFAULT 0 NOT NULL,
    nombre_erreurs integer DEFAULT 0 NOT NULL,
    message text,
    CONSTRAINT ck_import_job_statut CHECK (((statut)::text = ANY ((ARRAY['EN_ATTENTE'::character varying, 'EN_COURS'::character varying, 'REUSSI'::character varying, 'ECHOUE'::character varying])::text[])))
);


--
-- Name: import_job_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.import_job_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: import_job_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.import_job_id_seq OWNED BY public.import_job.id;


--
-- Name: paroisse; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.paroisse (
    id integer NOT NULL,
    nom character varying(150) NOT NULL,
    carte_qgis public.geometry(Polygon,4326),
    district_id integer NOT NULL,
    responsable_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_paroisse_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: paroisse_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.paroisse_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: paroisse_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.paroisse_id_seq OWNED BY public.paroisse.id;


--
-- Name: photo; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.photo (
    id integer NOT NULL,
    url character varying(255) NOT NULL,
    description character varying(255),
    date_ajout date DEFAULT CURRENT_DATE,
    type_entite character varying(50) NOT NULL,
    entite_id integer NOT NULL
);


--
-- Name: photo_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.photo_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: photo_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.photo_id_seq OWNED BY public.photo.id;


--
-- Name: region; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.region (
    id integer NOT NULL,
    nom character varying(150) NOT NULL,
    carte_qgis public.geometry(Polygon,4326),
    diocese_id integer NOT NULL,
    responsable_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_region_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: region_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.region_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: region_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.region_id_seq OWNED BY public.region.id;


--
-- Name: ressource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.ressource (
    id integer NOT NULL,
    nom character varying(150) NOT NULL,
    adresse character varying(255),
    localisation public.geometry(Point,4326),
    type_id integer,
    eglise_id integer,
    responsable_id integer,
    etat smallint DEFAULT 1 NOT NULL,
    CONSTRAINT ck_ressource_etat CHECK ((etat = ANY (ARRAY[1, '-1'::integer])))
);


--
-- Name: ressource_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.ressource_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: ressource_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.ressource_id_seq OWNED BY public.ressource.id;


--
-- Name: role; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.role (
    id integer NOT NULL,
    nom character varying(100) NOT NULL,
    niveau integer NOT NULL,
    description text,
    CONSTRAINT ck_role_niveau CHECK ((niveau >= 1))
);


--
-- Name: role_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.role_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: role_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.role_id_seq OWNED BY public.role.id;


--
-- Name: type_ressource; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.type_ressource (
    id integer NOT NULL,
    nom character varying(100) NOT NULL
);


--
-- Name: type_ressource_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.type_ressource_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: type_ressource_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.type_ressource_id_seq OWNED BY public.type_ressource.id;


--
-- Name: utilisateur; Type: TABLE; Schema: public; Owner: -
--

CREATE TABLE public.utilisateur (
    id integer NOT NULL,
    nom_utilisateur character varying(100) NOT NULL,
    mot_de_passe character varying(255) NOT NULL,
    actif boolean DEFAULT true,
    clerge_id integer
);


--
-- Name: utilisateur_id_seq; Type: SEQUENCE; Schema: public; Owner: -
--

CREATE SEQUENCE public.utilisateur_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


--
-- Name: utilisateur_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: -
--

ALTER SEQUENCE public.utilisateur_id_seq OWNED BY public.utilisateur.id;


--
-- Name: clerge id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.clerge ALTER COLUMN id SET DEFAULT nextval('public.clerge_id_seq'::regclass);


--
-- Name: contribution id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contribution ALTER COLUMN id SET DEFAULT nextval('public.contribution_id_seq'::regclass);


--
-- Name: diocese id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diocese ALTER COLUMN id SET DEFAULT nextval('public.diocese_id_seq'::regclass);


--
-- Name: district id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.district ALTER COLUMN id SET DEFAULT nextval('public.district_id_seq'::regclass);


--
-- Name: eglise id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eglise ALTER COLUMN id SET DEFAULT nextval('public.eglise_id_seq'::regclass);


--
-- Name: horaire_culte id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.horaire_culte ALTER COLUMN id SET DEFAULT nextval('public.horaire_culte_id_seq'::regclass);


--
-- Name: import_erreur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_erreur ALTER COLUMN id SET DEFAULT nextval('public.import_erreur_id_seq'::regclass);


--
-- Name: import_fichier id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_fichier ALTER COLUMN id SET DEFAULT nextval('public.import_fichier_id_seq'::regclass);


--
-- Name: import_job id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_job ALTER COLUMN id SET DEFAULT nextval('public.import_job_id_seq'::regclass);


--
-- Name: paroisse id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paroisse ALTER COLUMN id SET DEFAULT nextval('public.paroisse_id_seq'::regclass);


--
-- Name: photo id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.photo ALTER COLUMN id SET DEFAULT nextval('public.photo_id_seq'::regclass);


--
-- Name: region id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.region ALTER COLUMN id SET DEFAULT nextval('public.region_id_seq'::regclass);


--
-- Name: ressource id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ressource ALTER COLUMN id SET DEFAULT nextval('public.ressource_id_seq'::regclass);


--
-- Name: role id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.role ALTER COLUMN id SET DEFAULT nextval('public.role_id_seq'::regclass);


--
-- Name: type_ressource id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.type_ressource ALTER COLUMN id SET DEFAULT nextval('public.type_ressource_id_seq'::regclass);


--
-- Name: utilisateur id; Type: DEFAULT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.utilisateur ALTER COLUMN id SET DEFAULT nextval('public.utilisateur_id_seq'::regclass);


--
-- Data for Name: clerge; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.clerge (id, nom, prenom, date_naissance, hierarchie, telephone, email, role_id, etat) FROM stdin;
1	Compte import	\N	\N	Évêque	\N	\N	1	1
2	RANARIVELO	Samoela Jaona	\N	Évêque	+261 34 84 372 18	jranarivelo@yahoo.com	1	1
3	RAMAROLAHY	Augustin	\N	Doyen	+261 34 96 860 37	revramarolahyaugustin@gmail.com	3	1
4	MARCELLIN	Pascal	\N	Diacre	+261 34 08 255 80	pascalmarce@gmail.com	6	1
5	RAKOTONIRINA	Lantoniaina	\N	Presbytère	+261 34 43 196 11	therevdlantoniaina@gmail.com	4	1
6	RALAMBOMANANA	Jocelin	\N	Presbytère	+261 34 03 794 86	revjoce@yahoo.fr	4	1
7	RAMAROSATA	Jean Christian	\N	Presbytère	+261 34 13 293 00	\N	4	1
8	RAMAROSAONA	Pierre	\N	Presbytère	+261 34 84 492 95	\N	4	1
9	ANDRIANJAKA	Nomenjanahary Rivosoa Michel	\N	Doyen	+261 34 01 099 72	rivosoamichel@gmail.com	3	1
10	RAKOTOARIVONY	Harisendra	\N	Presbytère	+261 34 90 667 75	reverendharisendra@yahoo.com	4	1
11	TODISOANIAINA	Marcellin	\N	Presbytère	+261 34 19 280 87	\N	4	1
12	RAFIDIMANANA	Joachin Théodore	\N	Presbytère	+261 34 41 596 24	revjoachintheodore@gmail.com	4	1
13	RAKOTONDRAVELO	Jean Pierre	\N	Presbytère	+261 34 95 824 41	\N	4	1
14	RAKOTOSON	Jeriah Nidah	\N	Presbytère	+261 34 64 817 08	jeriahnidah@gmail.com	4	1
15	RAJARISON	Olivier Charles	\N	Doyen	+261 34 37 519 05	orajarison@gmail.com	3	1
16	RAKOTONIRINA	Espérant Kennedy	\N	Presbytère	+261 34 87 144 78	\N	4	1
17	RATSIMBAZAFY	Zandrisoa Josua	\N	Presbytère	+261 34 63 515 73	zandrisoajosua@gmail.com	4	1
18	RANJATOARIMANANA	Herilala Nadia	\N	Presbytère	+261 34 19 534 47	\N	4	1
19	RAHENIARIJAONA	Jean Clément	\N	Presbytère	+261 34 39 995 22	revraheniarijaona@gmail.com	4	1
20	RAHAJANIAINA	Jean Claude Arsène	\N	Diacre	+261 34 19 747 57	\N	6	1
21	RANDRIANIAINA	Olivier	\N	Presbytère	+261 34 90 328 19	\N	4	1
22	RAKOTOARIVONY	Lalaina Harimisa	\N	Doyen	+261 34 45 383 09	revrakoto@gmail.com	3	1
23	RASAMOELIMAMY	Armanda	\N	Diacre	+261 34 29 606 15	mamyr5337@gmail.com	6	1
24	RATSIMBAZAFY	Solofoniaina Sarobidy	\N	Diacre	+261 38 69 087 62	bidytsimba@gmail.com	6	1
25	RAKOTONDRATSIMBA	Santatriniaina Rijasoa	\N	Presbytère	+261 34 73 264 79	nysantatrarijasoa@gmail.com	4	1
26	RAMAROSAONA	Roméo Pierre Mampionona	\N	Presbytère	+261 34 53 637 54	romeomampionona@gmail.com	4	1
27	RANDRIANAKOTO	\N	\N	Diacre	+261 34 18 149 11	\N	6	1
28	ANDRIAMANGA	David	\N	Doyen	+261 34 43 899 99	\N	3	1
29	ANDRIANOMENJANAHARY	Santatriniaina Jeannot	\N	Presbytère	+261 34 75 704 30	\N	4	1
30	RAZAFIARISON	Maurice	\N	Presbytère	+261 38 49 345 49	\N	4	1
31	MARCEL	David	\N	Presbytère	+261 34 12 900 84	\N	4	1
32	RALAITSIFERANA	Fenitriniaina Patrick	\N	Presbytère	+261 34 36 825 69	revfenitrapatrick@gmail.com	4	1
33	RAKOTOVAHINY	Solomon Augustin	\N	Doyen	+261 34 70 847 13	\N	3	1
34	RANDRIAMBOLOLONA	Mamy Nirina Jean Christian	\N	Presbytère	+261 34 73 671 84	mrandriambololona400@gmail.com	4	1
35	RAOBISON	Jean Emile	\N	Diacre	+261 38 50 932 63	\N	6	1
36	RAJAONARIVONY	Andriananja	\N	Presbytère	+261 33 24 669 58	revandriananja@gmail.com	4	1
37	RAJARISON	Valiha Fehizoro	\N	Presbytère	+261 34 64 732 14	\N	4	1
38	RAKOTOMANANA	Rijaniaina	\N	Presbytère	+261 34 72 592 40	rakotomananarijaniaina@gmail.com	4	1
39	RAKOTONIAINA	Stéphane	\N	Doyen	+261 34 03 774 97	rakotoniainastephane75@gmail.com	3	1
40	RANDRIAMORA	Eugène Edmond	\N	Presbytère	+261 34 53 307 25	eugenerandriamora@gmail.com	4	1
41	RANDRIAMHARITRA	Jean Victor	\N	Presbytère	+261 34 16 417 12	revvictor620@gmail.com	4	1
42	RAKOTOARINORO	Tahiriniaina Todisoa	\N	Presbytère	+261 34 39 187 65	\N	4	1
43	RANDRIAMIRADO	Abdon Michel	\N	Presbytère	+261 38 25 200 16	\N	4	1
44	RAKOTOARISOA	Elysa	\N	Presbytère	+261 34 05 451 34	elierakotoarisoa@gmail.com	4	1
45	RAHARIJAONA	David Helson	\N	Archidiacre	+261 34 59 797 60	revdave@gmail.com	2	1
46	RAKOTO	Albert Frédéric	\N	Presbytère	+261 34 06 387 51	rakotoalbertfrederic@gmail.com	4	1
47	RAKOTOARISOA	Jeannot	\N	Archidiacre	+261 34 74 849 02	revjeannorak@gmail.com	2	1
48	RANAIVOARISON	Tojonirina Christien	\N	Presbytère	+261 34 89 019 84	\N	4	1
49	RAKOTONDRATSIMBA	Solofo Jean José	\N	Presbytère	+261 34 93 035 12	revjoserakotondratsimba@gmail.com	4	1
50	RASOLOMAMPIONONA	Jean Albert	\N	Presbytère	+261 34 61 894 32	\N	4	1
51	RAZAKARIHASY	Solofonirina Olivier	\N	Doyen	+261 34 29 578 83	razakariasysolofonirina@gmail.com	3	1
52	RABEMANANJARA	Micka Dieu Rolland	\N	Presbytère	+261 34 16 517 00	rabemananjaramicka724@gmail.com	4	1
53	RAKOTONIRINA	Hasina Fanantenantsoa	\N	Presbytère	+261 38 11 473 70	\N	4	1
54	RAVALOSOA	Jean Roger	\N	Presbytère	+261 34 10 420 53	ravalosoajeanroger@gmail.com	4	1
55	RANDRIAMIALINARIVO	Tanjoniaina Fevriezido	\N	Diacre	+261 34 33 011 74	\N	6	1
56	RAKOTONANDRIANINA	Mahery Angelin	\N	Presbytère	+261 34 16 708 08	\N	4	1
57	RANDRIANARIMANANA	Jean Richard Vernon	\N	Presbytère	+261 34 41 122 67	ranvernon25@gmail.com	4	1
58	RANAIVO	Georges	\N	Presbytère	\N	\N	4	1
59	RANIVOSON	Herinjaka Parfin	\N	Presbytère	+261 34 76 796 21	parfinranivoson@gmail.com	4	1
60	RAKOTOARIMALALA	Andonirina	\N	Presbytère	+261 38 50 040 72	\N	4	1
61	RANDRIANANTOANDRO	Thomas Lezoma	\N	Doyen	+261 34 10 156 64	\N	3	1
62	RAKOTOMALALA	Onimahery Tahiry	\N	Presbytère	+261 34 24 802 13	\N	4	1
63	RANDRIANARISOA	Solofiniaina	\N	Presbytère	+261 34 24 652 21	revsoloniaina@gmail.com	4	1
64	RAMBOLANIRINA	Charles	\N	Diacre	+261 34 12 100 91	\N	6	1
65	RAKOTONDRAZANANY	PHilibert	\N	Presbytère	+261 34 99 381 09	\N	4	1
66	RAMARO	Elson Fidéle	\N	Doyen	+261 34 69 382 19	elsonfidele@gmail.com	3	1
67	RABEMANANJARA	Jean	\N	Presbytère	+261 34 80 335 23	\N	4	1
68	RAKOTONIAINA	Georges	\N	Presbytère	+261 34 20 411 28	\N	4	1
69	RANAIVOSOA	Soloniaina Dimbisoa Marcellin	\N	Presbytère	+261 34 59 172 62	\N	4	1
70	RENIDY	Jean François	\N	Diacre	+261 34 39 117 24	\N	6	1
71	RAKOTONINDRIANA	Herimanantsoa Jacky	\N	Presbytère	+261 34 39 994 22	herimanantsoajacky@gmail.com	4	1
72	RANAIVOARISOA	Olivaniaina	\N	Presbytère	+261 38 54 110 33	reverendoliva@gmail.com	4	1
73	RAMANDIMBISOA	Richard Rémi	\N	Doyen	+261 38 29 566 50	\N	3	1
74	RAMANANARIVO	Tojoniaina Michel	\N	Presbytère	+261 34 94 682 62	revtojoniainamichel@gmail.com	4	1
75	RANAIVOARIVELO	Vonjisoa Tahiana	\N	Presbytère	+261 34 39 348 17	revranaivoarivelo@yahoo.fr	4	1
76	RANDRIANARIVELO	Solofomanotrona	\N	Presbytère	+261 34 64 758 89	revrsolofom@gmail.com	4	1
77	ANDRIAMAHENO	Robison Emira	\N	Presbytère	+261 34 28 169 52	rrevemira@yahoo.com	4	1
78	RAKOTOARISON	Solofoniaina Ernest	\N	Presbytère	+261 34 79 125 41	rakotoarisonsoloniainaernest@gmail.com	4	1
79	RANDRIANJATO	Rova Vahatraina Passisclin	\N	Diacre	+261 34 33 263 13	\N	6	1
80	ANDRIAMANAITRASOA	Jean Tsinampoizina	\N	Diacre	+261 34 24 920 57	andriamanaitrasoa1993@gmail.com	6	1
81	RAKOTONDRAZAFY	Nasoloniaina Mamy	\N	Diacre	+261 34 08 198 56	\N	6	1
82	RAMENJASOA	Solofoniaina Jean Rico	\N	Diacre	+261 34 39 224 19	\N	6	1
83	ANDRIAMANDIMBY	Eddison	\N	Diacre	+261 34 91 587 60	\N	6	1
84	RANAIVOSOA	Nirina Alexis	\N	Diacre	+261 34 90 900 64	\N	6	1
85	RABENARIVO	Mamy Hery Tiavina	\N	Diacre	+261 34 99 673 53	\N	6	1
86	RANDRIATSAMIMANANA	Hanitrarivo Yves	\N	Diacre	+261 34 24 586 59	\N	6	1
87	NOMENJANAHARY ZAKARIASY	Todd Michel	\N	Diacre	+261 34 53 570 13	\N	6	1
88	RAOILY	Herzo Mamy	\N	Presbytère	+261 34 16 790 66	revzo@yahoo.fr	4	1
\.


--
-- Data for Name: contribution; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.contribution (id, type_entite, entite_id, action, date_contribution, statut, commentaire, date_validation, utilisateur_id, validateur_id) FROM stdin;
\.


--
-- Data for Name: diocese; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.diocese (id, nom, carte_qgis, presentation, coordonnees, responsable_id, etat) FROM stdin;
1	DIOSESY ANTANANARIVO	\N	\N	\N	2	1
\.


--
-- Data for Name: district; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.district (id, nom, carte_qgis, region_id, responsable_id, etat) FROM stdin;
1	AMBANIDIA	\N	3	3	1
2	AMBATOHARANANA	\N	1	9	1
3	AMBATONDRAZAKA	\N	3	15	1
4	ANKADIFOTSY	\N	3	22	1
5	ANOSIBE AN'ALA	\N	3	28	1
6	ANOSIZATO	\N	1	33	1
7	ANTSIRABE	\N	2	39	1
8	AVARATRANJOMA	\N	1	45	1
9	KATEDRALY	\N	2	47	1
10	MAHITSY	\N	1	51	1
11	MIANDRARIVO	\N	2	61	1
12	RAMAINANDRO	\N	2	66	1
13	TSIROANOMANDIDY	\N	2	73	1
\.


--
-- Data for Name: eglise; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.eglise (id, nom, adresse, localisation, historique, lien_facebook, paroisse_id, responsable_id, etat) FROM stdin;
1	EEM Santa Petera Ambanidia	\N	0101000020E6100000E4F4F57CCDC447403D7FDAA84EEB32C0	\N	\N	1	3	1
2	EEM Santa Jaona Ambohimanambola	\N	0101000020E61000005DF92CCF83CD47400B96EA025EF232C0	\N	\N	1	5	1
3	EEM Santa Jaona Ambohimangakely	\N	0101000020E610000022A64412BDCC4740336FD575A8E632C0	\N	https://web.facebook.com/eemsantajaona	2	6	1
4	EEM Santa Marka Antsahatsiresy	\N	0101000020E6100000A359D93EE4C747408F1CE90C8CD432C0	\N	\N	2	6	1
5	EEM Santa Barnabasy Ankadiefajoro	\N	0101000020E610000005323B8BDECF4740137D3ECA88CB32C0	\N	\N	3	7	1
6	EEM Santa Petera Ambatomalaza	\N	0101000020E6100000CA1B60E63BD447401C261AA4E0C532C0	\N	\N	3	7	1
7	EEM Santa Andrea Ankadivoribe	\N	0101000020E61000003B014D840DCD47401021AE9CBDBB32C0	\N	\N	3	7	1
8	EEM Santa Lioka Ambodirano	\N	0101000020E6100000D1217024D0D4474019C748F608C932C0	\N	\N	3	7	1
9	EEM Santa Rehetra Manohisoa	\N	0101000020E6100000A0C6BDF90DD547406ABC749318D832C0	\N	https://web.facebook.com/profile.php?id=61568990462538	4	8	1
10	EEM tsy manantsiny Tsararay	\N	0101000020E6100000115322895ED2474065389ECF80D632C0	\N	https://web.facebook.com/tsararay	4	8	1
11	EEM Santa Paoly Andranomanjaka	\N	0101000020E6100000D4EE5701BED34740B6F292FFC9D332C0	\N	\N	4	8	1
12	EEM Santa Josefa Ambohijanaka	\N	0101000020E610000016A5846055D147403C84F1D3B8D732C0	\N	https://web.facebook.com/profile.php?id=100083834852525	4	8	1
13	EEM Santa Paoly Ambatoharanana	\N	0101000020E6100000FD851E317AC24740F44D9A0645C332C0	\N	\N	5	10	1
14	EEM Santa Laurent Mahatsindry	\N	0101000020E6100000F8DF4A766CC247402F89B3226ABE32C0	\N	\N	5	10	1
15	EEM Santa Mikaela Amboatany	\N	0101000020E610000010255AF278C44740FD4E93196FC332C0	\N	https://web.facebook.com/profile.php?id=100068867876299	6	13	1
16	EEM Imanoela Antandrokomby Ambohimanga Rova	\N	0101000020E610000010CB660E49C7474041D47D0052C332C0	\N	\N	6	13	1
17	EEM Santa Jakoba Antanetikely	\N	0101000020E610000020D3DA34B6C34740156F641EF9BF32C0	\N	\N	6	13	1
18	EEM Santa Bartolomeo Ambohimarina	\N	0101000020E6100000881057CEDEBF47402FE1D05B3CC832C0	\N	\N	7	9	1
19	EEM Trinite Masina Ambodifasina	\N	0101000020E6100000FEB968C878C2474089230F4416CD32C0	\N	\N	7	9	1
20	EEM Andro Niakarana Ankadimbazimba	\N	0101000020E6100000E42EC214E5C04740C25087156EC532C0	\N	\N	7	9	1
21	EEM Santa Jakoba Ambohidava	\N	0101000020E6100000BF45274BADBF4740EC89AE0B3FC432C0	\N	\N	7	9	1
22	EEM Trinite masina antanetibe zazamanga	\N	0101000020E610000056D5CBEF34BD47407F87A2409FA832C0	\N	\N	8	11	1
23	EEM Santa Lioka Ankafotra	\N	0101000020E6100000FC6D4F90D8BA47407920B24813AB32C0	\N	\N	8	11	1
24	EEM Santa Petera ambohimahiratra	\N	0101000020E6100000BF9EAF592EB9474020990E9D9EA332C0	\N	\N	8	11	1
25	EEM Amparihy miarinarivo	\N	0101000020E6100000320395F1EFBD4740FCA9F1D24DA632C0	\N	\N	8	11	1
26	EEM Santa Lioka Belanitra	\N	0101000020E61000003A419B1C3EBF4740F75AD07B63C032C0	\N	\N	9	12	1
27	EEM Santa Marka Ambalamasina	\N	0101000020E6100000E204A6D3BAB947402C0E677E35BF32C0	\N	\N	9	12	1
28	EEM Santa Simona sy Santa Joda Mananjara	\N	0101000020E61000009D499BAA7BBC4740617138F3ABBD32C0	\N	\N	9	12	1
29	EEM Antanetibe IV-Ambohibarikely	\N	\N	vondrom-bavaka	\N	9	12	1
30	EEM Santa Simona sy Joda Malaza	\N	0101000020E6100000ACE0B721C6C54740C0E8F2E670CD32C0	\N	\N	10	14	1
31	EEM Santa Barnabasy Mahatsinjo	\N	0101000020E6100000FCFCF7E0B5C34740D8D47954FCC732C0	\N	\N	10	14	1
32	EEM Santa Jakoba Ambatondrazaka	\N	0101000020E610000075E5B33C0F36484043AD69DE71D231C0	\N	\N	11	15	1
33	EEM Santa Mikaely Ambohidava Manakambahiny	\N	0101000020E6100000780DFAD2DB294840EAE923F087D731C0	\N	\N	11	15	1
34	EEM Mahatsinjo Andilanomby	\N	0101000020E6100000138255F5F2294840CFBF5DF6EBD231C0	\N	\N	11	15	1
35	EEM Amboasary Gara	\N	0101000020E6100000348639419B2248403E3F8C101E7132C0	\N	\N	11	16	1
36	EEM Santa Petera Andreba Gara	\N	0101000020E61000006494675E0E414840C1E61C3C13A231C0	\N	https://web.facebook.com/profile.php?id=61596433880427&locale=fr_FR	12	17	1
37	EEM Santa Bartolomeo Andranomena	\N	0101000020E61000004E98309A9543484069C70DBF9B8A31C0	\N	\N	12	17	1
38	EEM Santa Matio Kaloara	\N	0101000020E61000009BAC510FD14A48402EC72B103D7D31C0	\N	\N	12	17	1
39	EEM Santa Mikaely Lohafasika	\N	0101000020E61000003082C64CA24648403E59315C1D9C31C0	\N	\N	12	17	1
40	EEM Trinite masina Mahatsinjo	\N	0101000020E6100000CF328B506C1548401DCC26C0B0C831C0	\N	\N	13	18	1
41	EEM Santa Paoly Manakambahiny	\N	0101000020E610000089B2B794F32548402DD2C43BC0DB31C0	\N	\N	13	18	1
42	EEM Santa Paoly Ambohimadera moramanga	\N	0101000020E61000004033880FEC1C48408A1C226E4EF132C0	\N	https://web.facebook.com/profile.php?id=61575126874409&locale=fr_FR	14	19	1
43	EEM Anosimalaza Vodiriana	\N	0101000020E61000007768588CBA02484019E42EC214FD32C0	\N	\N	14	19	1
44	EEM Ampasipotsy Mandilaza VB	\N	0101000020E61000006A166877480348409ACC785BE9B132C0	\N	\N	14	20	1
45	EEM Santa Petera Ambanitsena	\N	0101000020E6100000A46C91B41BDF4740473EAF78EA8532C0	\N	\N	15	21	1
46	EEM Santa Mikaely Antenetibe Nord	\N	0101000020E61000008315A75A0BDF47403108AC1C5A9C32C0	\N	\N	15	21	1
47	EEM Trinite Masina Ampetsapetsa	\N	0101000020E61000009622F94A20E147406823D74D298B32C0	\N	\N	15	21	1
48	EEM Ambohibary	\N	0101000020E6100000F566D47C95DA4740FCC22B499E7B32C0	vondrom-bavaka	\N	15	21	1
49	EEM Vohitrarivo	\N	0101000020E6100000DA01D71533DC474047ACC5A7008832C0	vondrom-bavaka	\N	15	21	1
50	EEM Santa Filipo Santa Jakoba Ankadifotsy	\N	0101000020E6100000804A95287BC3474000CADFBDA3E632C0	\N	https://web.facebook.com/eemankadifotsy/?locale=fr_FR	16	22	1
51	EEM Santa Lioka Betsimizara Anjozorobe	\N	0101000020E6100000677E350708F047401E54E23AC66D32C0	\N	\N	16	24	1
52	EEM Santa Lioka Ambinanindrano	\N	0101000020E610000023DBF97E6A304840ED647094BC7A33C0	\N	\N	17	25	1
53	EEM Santa Jakoba Valahivoka	\N	0101000020E610000087DC0C37E02F4840B891B245D27233C0	\N	\N	17	25	1
54	EEM Santa Tomasy Androrangavola	\N	0101000020E6100000D4D4B2B5BE2C48403BC780ECF57633C0	\N	\N	17	25	1
55	EEM Anosikely	\N	0101000020E6100000BBB4E1B034344840F58590F3FE7733C0	\N	\N	17	25	1
56	EEM Ambodimerana	\N	0101000020E61000008C31B08EE3354840B1E07EC0036F33C0	\N	\N	17	25	1
57	EEM Ambatolongo	\N	0101000020E6100000A47213B534354840AC394030476B33C0	vondrom-bavaka	\N	17	25	1
58	EEM Santa Matio Apostoly Maromitety	\N	0101000020E6100000064CE0D6DD3448408E588B4F016433C0	\N	\N	17	25	1
59	EEM Santa Marka Ambalatenina	\N	0101000020E610000059A31EA2D12D484007D3307C446433C0	\N	\N	17	25	1
60	EEM Sahamivaona	\N	0101000020E610000011001C7BF634484012F6ED24228033C0	vondrom-bavaka	\N	17	25	1
61	EEM analatsara	\N	0101000020E61000007E74EACA67394840A8E15B58378633C0	\N	\N	17	25	1
62	EEM tratramarina	\N	0101000020E6100000B62FA017EE264840BA6587F8877D33C0	vondrom-bavaka	\N	17	25	1
63	EEM anjinjabe vb	\N	0101000020E61000001D588E90813248407DCA3159DC6733C0	\N	\N	17	25	1
64	EEM Santa Lioka Ambohitsara	\N	0101000020E6100000BED9E6C6F40848407250C24CDB8733C0	\N	\N	18	26	1
65	EEM Santa Simona sy Joda Ampasimazava	\N	0101000020E61000001F2BF86D88074840AB967494838533C0	\N	\N	18	26	1
66	EEM Andavananavy	\N	0101000020E6100000486C770FD00D484038DA71C3EF8233C0	\N	\N	18	26	1
67	EEM Ambohimanakana Morarano	\N	0101000020E610000009FB7612110A4840809D9B36E38C33C0	\N	\N	18	26	1
68	EEM Ambalaomby	\N	0101000020E6100000FA6184F068FB4740745DF8C1F9BC33C0	vondrom-bavaka	\N	18	26	1
69	EEM Santa Marka Andonabe	\N	0101000020E6100000F54BC45BE7FF4740FC010F0C208033C0	\N	\N	18	27	1
70	EEM Tsaravinany	\N	0101000020E610000065A54929E8FE4740A41820D1047E33C0	vondrom-bavaka	\N	18	26	1
71	EEM Ambohimandroso	\N	0101000020E61000003D2CD49AE6FF47408410902FA17A33C0	\N	\N	18	26	1
72	EEM Santa Rehetra Ambohimanjaka	\N	0101000020E61000005709168733FF47401EF98381E77633C0	\N	\N	18	26	1
73	EEM Androrangasoa	\N	0101000020E61000008B54185B08FE4740F224E99AC97F33C0	vondrom-bavaka	\N	18	26	1
74	EEM Ambodiazovelona	\N	0101000020E610000093C6681D5501484058C51B99478633C0	\N	\N	18	26	1
75	EEM 'Ampasimaneva-Mangoro	\N	0101000020E6100000CEDF844204084840CDE9B298D86433C0	\N	\N	18	26	1
76	EEM Abela sy ny martiora malagasy Anosibe An'ala	\N	0101000020E61000002E73BA2C261A48402E742502D56F33C0	\N	\N	19	28	1
77	EEM Mahela1	\N	0101000020E6100000C005D9B27C17484074CFBA46CB5D33C0	\N	\N	19	28	1
78	EEM Santa mikaely sy ny anjely rehetra Ambodivona	\N	0101000020E610000061545227A01B48407EFFE6C5896733C0	\N	\N	19	28	1
79	EEM Santa rehetra Andranotapaka	\N	0101000020E610000076C58CF0F61A484020EBA9D5576B33C0	\N	\N	19	28	1
80	EEM Santa Rehetra Ampandroatraka	\N	0101000020E61000007C26FBE7692448407A6F0C01C06933C0	\N	\N	19	28	1
81	EEM Faravohitra	\N	0101000020E61000009E9ACB0D861C484099A0866F616133C0	\N	\N	19	28	1
82	EEM Maromby	\N	0101000020E6100000AD86C43D961A4840FD6A0E10CC7933C0	\N	\N	19	28	1
83	EEM Antenimbe	\N	0101000020E6100000D769A4A5F22048406CB07092E66F33C0	vondrom-bavaka	\N	19	28	1
84	EEM Ambohibary PK47	\N	0101000020E6100000DC80CF0F231C4840BEC11726534533C0	\N	\N	19	29	1
85	EEM Fanantenana	\N	0101000020E6100000F7EAE3A1EF204840787E5182FE4633C0	\N	\N	19	29	1
86	EEM Trinite Masina Volavandana	\N	0101000020E6100000C5E57805A21B4840A2B5A2CD713E33C0	\N	\N	19	29	1
87	EEM Andranomena	\N	0101000020E6100000077C7E182114484029CB10C7BA4833C0	\N	\N	19	29	1
88	EEM Santa Barnabasy Fiadanana	\N	0101000020E6100000CC6262F3711B48408E76DCF0BBAD33C0	\N	\N	20	30	1
89	EEM trinite masina Ambohimiadana	\N	0101000020E6100000EB1C03B2D71B4840825660C8EAA633C0	\N	\N	20	30	1
90	EEM santa mikaely Maromitety	\N	0101000020E610000024EEB1F4A11B4840FFE6C589AF9E33C0	\N	\N	20	30	1
91	EEM Ambodimanga	\N	0101000020E6100000D388997D1E234840069E7B0F97A433C0	\N	\N	20	30	1
92	EEM Fenoarivo	\N	0101000020E61000009B1BD31396244840F775E09C119533C0	\N	\N	20	30	1
93	EEM santa filipo santa jakoba Niarovana	\N	0101000020E61000006DAB59677C2148404CE3175E49B633C0	\N	\N	20	30	1
94	EEM ambodimerana vb	\N	0101000020E61000004B051555BF2048400A100533A69833C0	\N	\N	20	30	1
95	EEM Santa Lioka Longozabe	\N	0101000020E61000002063EE5A421A48409F93DE37BEBE33C0	\N	\N	20	30	1
96	EEM Santa Petera Ambodinivato	\N	0101000020E61000006553AEF02E174840D8BB3FDEABC633C0	\N	\N	20	30	1
97	EEM Ambodiarakely	\N	0101000020E610000085B18520071D4840D55B035B25C833C0	\N	\N	20	30	1
98	EEM Morarano	\N	0101000020E6100000E9B5D95889114840DF3653211EC533C0	\N	\N	20	30	1
99	EEM Santa Rehetra Mahela2	\N	0101000020E6100000B554DE8E703E484010751F80D47E33C0	\N	\N	21	31	1
100	EEM Fiadanana2	\N	0101000020E6100000E4839ECDAA3F48407FBC57AD4C8833C0	\N	\N	21	31	1
101	EEM Santa Jaona Ambodinonoka	\N	0101000020E610000085436FF1F042484084A0A3552D7D33C0	\N	\N	21	31	1
102	EEM Ambodivoara	\N	0101000020E6100000FEBAD39D27404840880E8123817E33C0	\N	\N	21	31	1
103	EEM Manarantsandry	\N	0101000020E61000003D450E11373D4840C2DD59BBED6A33C0	\N	\N	21	31	1
104	EEM Santa Jakoba Andranonaomby	\N	0101000020E61000001822A7AFE73F484015E5D2F8856F33C0	\N	\N	21	31	1
105	EEM Volove	\N	0101000020E6100000C173EFE1923F4840E7357689EAA533C0	\N	\N	21	31	1
106	EEM Santa Stefana Anatihazo	\N	0101000020E6100000AFCE31207BC14740F4F8BD4D7FEA32C0	\N	\N	22	32	1
107	EEM Santa Jaona Mpanao Batisa Anjanaminovola	\N	0101000020E610000055DB4DF04DBB4740D498107349ED32C0	\N	\N	23	33	1
108	EEM Santa Filipo Santa Jakoba Anosizato	\N	0101000020E6100000A9177C9A93BF4740D94125AE63F032C0	\N	\N	24	34	1
109	EEM SOAVINA	\N	0101000020E61000009D81919735C1474009168733BFF632C0	\N	https://web.facebook.com/profile.php?id=61577209942669	24	35	1
110	EEM Santa Rehetra Antrafonomby	\N	0101000020E61000001AC05B2041BD47401F1494A295E732C0	\N	\N	25	36	1
111	EEM Santa Mikaely Mandrosoa	\N	0101000020E61000000DA7CCCD37BE47403C139A2496E832C0	\N	\N	25	36	1
112	EEM Santa Matio Fiadanana	\N	0101000020E610000074CFBA46CBB147405455682096E532C0	\N	\N	26	37	1
113	EEM Trinite Masina Ambohidrazana	\N	0101000020E6100000A9F7544E7BB64740D49E927362EF32C0	\N	https://web.facebook.com/profile.php?id=61582411050044	26	37	1
114	EEM Santa Petera Ambatolava	\N	0101000020E6100000AE2D3C2F15AB4740B77EFACF9AE332C0	\N	\N	26	37	1
115	EEM Santa Lioka Morarano	\N	0101000020E61000003EB48F15FCB84740A3B1F677B60333C0	\N	\N	27	38	1
116	EEM Santa Mikaely sy ny Anjely rehetra Androhibe	\N	0101000020E6100000008DD2A57FBB4740DE58501894FD32C0	\N	\N	27	38	1
117	EEM Ankazomiriotra	\N	0101000020E6100000C7D63384634447406A8995D1C8A733C0	\N	\N	28	43	1
118	EEM Santa Laurent Ambohimanga	\N	0101000020E6100000C32D1F4949414740213D450E116F33C0	\N	\N	28	43	1
119	EEM Ambatofotsy	\N	0101000020E61000001B67D311C05347402FA2ED98BA8733C0	\N	\N	28	43	1
120	EEM Santa Maria Virjina Antanimenabe	\N	0101000020E610000071033E3F8C964740A6423C122F8733C0	\N	\N	29	42	1
121	EEM Santa Lioka Ampanazava	\N	0101000020E610000056BC9179E495474012BF620D178133C0	\N	\N	29	42	1
122	EEM Santa Jaona Evanjelista Ambohitrombalahy	\N	0101000020E610000086E3F90CA89947401C0A9FAD838333C0	\N	\N	29	42	1
123	EEM Santa Mikaely Antsirabe	\N	0101000020E6100000B72407EC6A84474087BF266BD4DF33C0	\N	\N	30	39	1
124	EEM Ambohibary	\N	0101000020E61000005D6F9BA91093474029CC7B9C69A233C0	\N	\N	30	39	1
125	EEM Santa Andrea Faratsiho	\N	0101000020E6100000A9BF5E61C179474003EFE4D3636733C0	\N	https://web.facebook.com/profile.php?id=61579844471843	31	40	1
126	EEM Trinite Masina Ambondrona	\N	0101000020E610000022C7D633846F47406090F469155D33C0	\N	\N	31	40	1
127	EEM Tsarafaritra	\N	0101000020E61000005D8940F50F6E474001FBE8D4955733C0	\N	\N	31	40	1
128	EEM Dango	\N	0101000020E6100000BDAC8905BE6C4740E481C8224D4833C0	\N	\N	31	40	1
129	EEM Santa Jakoba Faravohitra	\N	0101000020E610000060B1868BDC8147409031772D217B33C0	\N	\N	32	41	1
130	EEM Santa Jaona Mpanao Batisa Kianjasoa	\N	0101000020E610000022AB5B3D278547409B3A8F8AFF7733C0	\N	\N	32	41	1
131	EEM Imanoela Avarabonga	\N	0101000020E61000005DC2A1B778844740707D586FD48E33C0	\N	\N	32	41	1
132	EEM Santa Lioka Arivonimamo	\N	0101000020E61000001DCA5015539747408A73D4D1710133C0	\N	\N	33	44	1
133	EEM Santa Andrea Imerintsiatosika	\N	0101000020E610000066F50EB743A94740008DD2A57FF932C0	\N	\N	33	44	1
134	EEM Santa Mikaely Miarinarivo	\N	0101000020E6100000FEB8FDF2C9744740CD22145B41F332C0	\N	\N	33	44	1
135	EEM Trinite Masina Papango	\N	0101000020E61000003A75E5B33CAB4740191BBAD91FF432C0	\N	\N	33	44	1
136	Ambohitsitakatra (an-trano)	\N	\N	\N	\N	33	44	1
137	EEM Trinite Masina Avaratranjoma	\N	0101000020E6100000E197FA7953C347405C1B2AC6F9E732C0	\N	https://web.facebook.com/avaratranjoma.eem?locale=fr_FR	34	45	1
138	EEM Katedraly Santa Laurent Ambohimanoro	\N	0101000020E61000009C16BCE82BC4474017F19D98F5EA32C0	\N	https://web.facebook.com/profile.php?id=61557431234540	35	47	1
139	EEM Amboanjobe	\N	0101000020E610000047AAEFFCA2C24740F302ECA3530733C0	vondrom-bavaka	\N	35	47	1
140	EEM Santa MAtio Ambatolampy	\N	0101000020E61000005CACA8C134B84740AB21718FA55F33C0	\N	\N	35	49	1
141	EEM Santa Barnabasy Andriambilany	\N	0101000020E6100000B9A5D590B8BB47407AAA436E865333C0	\N	\N	35	49	1
142	EEM Santa Petera Ampahimanga	\N	0101000020E6100000C13A8E1F2AA54740166D8E739BC432C0	\N	\N	36	57	1
143	EEM Trinite Masina Andrianjoky	\N	0101000020E61000008A027D224FA847409911DE1E84C432C0	\N	\N	36	57	1
144	EEM Santa Mikaely sy ny anjely rehetra Bemasoandro	\N	0101000020E61000004DA3C9C518A447408F8B6A1151BC32C0	\N	\N	36	57	1
145	EEM Abela sy ny maritiora malagasy Ambohipiainana	\N	0101000020E61000009BC937DBDCA447402C45F29540CE32C0	\N	\N	36	57	1
146	EEM Santa Petera Anjazafohy	\N	0101000020E610000086730D3334B84740AB5E7EA7C9CC32C0	\N	\N	37	50	1
147	EEM Santa Bartolomeo Antsampanimahazo	\N	0101000020E61000009A27D714C8B647401DE6CB0BB0CB32C0	\N	\N	37	50	1
148	EEM Santa Lioka Antangirika	\N	0101000020E610000037177FDB13B6474087DD770C8FC132C0	\N	\N	37	50	1
149	EEM Trinite Masina Ankadindravola	\N	0101000020E6100000F0181EFB59BE4740D542C9E4D4D232C0	\N	https://web.facebook.com/profile.php?id=61590440176736	38	51	1
150	EEM Santa Mikaela Talatamaty	\N	0101000020E6100000C30FCEA78EBB47401E37FC6EBAD532C0	\N	\N	38	51	1
151	EEM Santa Mikaela Ankazobe	\N	0101000020E6100000A915A6EF358E4740DA01D715335232C0	\N	\N	39	52	1
152	EEM Trinite Masina Mahatsinjo Maevatanana	\N	0101000020E6100000180B43E4F481474094F7713447BE31C0	\N	\N	39	53	1
153	EEM Mahazina	\N	0101000020E61000001A4E999B6F864740AC376A85E94332C0	\N	\N	39	52	1
154	EEM Santa Lioka Tsarasaotra	\N	0101000020E610000088821953B0884740DDEEE53E395E32C0	\N	\N	39	52	1
155	EEM Epifany Ialanana	\N	0101000020E61000008C14CAC2D7B94740103E9468C9CF32C0	\N	\N	40	54	1
156	EEM Santa Marka Tsinjohasina	\N	0101000020E6100000AE2990D959B84740062E8F3523CF32C0	\N	\N	40	54	1
157	EEM Santa Lioka Mahitsy	\N	0101000020E61000008EEA7420EBAB474059897956D2BE32C0	\N	\N	41	56	1
158	EEM Santa Matio Morarano	\N	0101000020E6100000C4094CA775AF4740CC63CDC820CB32C0	\N	\N	41	56	1
159	EEM Santa Marka Marinjina	\N	0101000020E61000001D007157AFB047404CFF9254A6BC32C0	\N	\N	41	56	1
160	EEM Santa Jaona Ambohimandray	\N	0101000020E610000056D28A6F28AE4740E8853B1746C632C0	\N	\N	41	56	1
161	EEM Santa Jaona Tsarahonenana	\N	0101000020E61000007D40A033699D4740DF37BEF6CCA632C0	\N	\N	42	58	1
162	EEM Trinite Masina Andranovelona	\N	0101000020E61000005E807D74EAA24740F2EF332E1CA432C0	\N	\N	42	58	1
163	EEM Santa Jakoba Sambaina	\N	0101000020E6100000601DC70F959447400DC4B299438232C0	\N	\N	42	58	1
164	EEM Santa Rehetra Ambolontsangana	\N	0101000020E6100000BDAB1E300F6D4740DD7A4D0F0A7233C0	\N	\N	43	59	1
165	EEM Santa Bartolomeo Amboangivy	\N	0101000020E61000007EE4D6A4DB684740DECA129D656E33C0	\N	\N	43	59	1
166	EEM Santa Petera Ambarinomby	\N	0101000020E61000005969520ABA614740100533A6606533C0	\N	\N	43	59	1
167	EEM Amparihy kely	\N	0101000020E6100000F52A323A20654740A8514832AB6F33C0	\N	\N	43	59	1
168	EEM Ambatolahy lovasoa	\N	0101000020E61000006002B7EEE66D47401F84807C096D33C0	\N	\N	43	59	1
169	EEM Santa Paoly Manarintsoa	\N	0101000020E6100000FBEAAA402D5C4740CB85CABF967B33C0	\N	\N	44	60	1
170	EEM Trinite Masina Fiantsonana	\N	0101000020E6100000960A2AAA7E5F47408AE3C0ABE57A33C0	\N	\N	44	60	1
171	EEM Tsarazaza maikaky	\N	0101000020E610000057790261A75C47401EF98381E78A33C0	\N	\N	44	60	1
172	EEM Santa Mikaely Fiadanana	\N	0101000020E610000038876BB5875F4740ADC1FBAA5C7C33C0	\N	\N	44	60	1
173	EEM Mahazina	\N	0101000020E6100000249D819197654740E44BA8E0F07633C0	\N	\N	44	60	1
174	EEM Santa Stefana Miandrarivo	\N	0101000020E61000007F880D164E60474001F9122A387033C0	\N	\N	45	61	1
175	EEM Santa Lioka Miarinarivokely	\N	0101000020E610000057AF22A303604740AE8218E8DA6733C0	\N	\N	45	61	1
176	EEM Santa Jaona Mariana	\N	0101000020E61000000F63D2DF4B5747408C2FDAE3857033C0	\N	\N	45	61	1
177	EEM Tsaramandroso	\N	0101000020E61000001689096AF85A474089D1730B5D7133C0	\N	\N	45	61	1
178	EEM Santa Jaona Mpanao Batisa Avaradrano	\N	0101000020E61000006D5853591462474080643A747A6233C0	\N	\N	46	62	1
179	EEM Morarano	\N	0101000020E6100000C6DFF604895B4740ECDFF599B36233C0	\N	\N	46	62	1
180	EEM Tsinjoarivo	\N	0101000020E6100000D4282499D55547400F27309DD65D33C0	\N	\N	46	62	1
181	EEM Santa Jakoba Antanetibe	\N	0101000020E61000009E5DBEF561594740508E0244C16433C0	\N	\N	46	62	1
182	EEM Antoby	\N	0101000020E61000004C530438BD5F4740FF78AF5A996033C0	\N	\N	46	62	1
183	EEM Santa Jaona Ambatofotsy	\N	0101000020E6100000F701486DE28C47409CA223B9FC6733C0	\N	\N	47	68	1
184	EEM Santa Paoly Ambohiborona	\N	0101000020E61000005FB532E1978E47409F76F86BB26633C0	\N	\N	47	68	1
185	EEM Santa Jakoba Ambohitraivo	\N	0101000020E61000003D49BA66F28547403FA9F6E9784433C0	\N	\N	48	63	1
186	EEM Santa Petera Miarinkofeno	\N	0101000020E6100000006F8104C587474069006F81044D33C0	\N	\N	48	63	1
187	EEM Santa Jakoba Manalalondo	\N	0101000020E6100000C286A757CA8E47405FB532E1974233C0	\N	\N	48	64	1
188	EEM Santa Laurent Ambatohatsipy	\N	0101000020E6100000BAA0BE654E7F47409E98F562283733C0	\N	\N	48	63	1
189	EEM Santa Mikaely Andranonanahary	\N	0101000020E6100000253B3602F17E4740D34D6210585933C0	\N	\N	49	67	1
190	EEM Santa Jaona Mpanao Batisa Imanga Manampisoa	\N	\N	\N	\N	49	67	1
191	EEM Santa Jakoba Ambodiala	\N	0101000020E6100000774A07EBFF7C4740AA605452274833C0	\N	\N	49	67	1
192	EEM Andraiketa	\N	0101000020E61000001FD7868A71764740C55565DF154933C0	\N	\N	49	67	1
193	EEM Santa Petera Avaratrakolahy	\N	0101000020E61000001A34F44F708147402849D74CBE6933C0	\N	\N	50	65	1
194	EEM Santa Jakoba Andranomangamanga	\N	0101000020E61000004C546F0D6C854740C02154A9D96B33C0	\N	\N	50	65	1
195	EEM Santa Maria Virjina Analandambo	\N	0101000020E6100000A56B26DF6C8347400BB5A679C77133C0	\N	\N	50	65	1
196	EEM ankenihenibe	\N	0101000020E6100000FDA02E52287F4740DDB1D826156933C0	\N	\N	50	65	1
197	EEM Santa Rehetra Ramainandro	\N	0101000020E61000006B65C22FF57F47402F8672A25D4D33C0	\N	https://web.facebook.com/EEM.Ramainandro	51	66	1
198	EEM Santa Laurent Tsiafakamboa	\N	0101000020E61000004EEE77280A844740A67EDE54A45233C0	\N	\N	51	66	1
199	EEM Santa Petera Manarivo	\N	0101000020E61000003C84F1D3B87F4740E63FA4DFBE4233C0	\N	\N	51	66	1
200	EEM Santa Petera Mahasolo	\N	0101000020E61000000729780AB92E474032E719FB921D33C0	\N	\N	53	69	1
201	EEM Santa Lioka Fenomanana	\N	0101000020E610000008CC43A67C2447409E42AED4B32433C0	\N	\N	53	69	1
202	EEM Manohisoa Ampasika	\N	0101000020E61000000A4CA7751B144740AB933314774833C0	\N	\N	53	69	1
203	EEM Analamiranga	\N	0101000020E6100000321EA5129E224740C0B33D7AC33D33C0	\N	\N	53	69	1
204	EEM Anosiarivo	\N	0101000020E61000006803B00111264740BD35B055822133C0	\N	\N	53	69	1
205	EEM Trinite Masina Amparihikambana anivosoa	\N	0101000020E61000001F115322892A4740D0EFFB372F2A33C0	\N	\N	53	69	1
206	EEM Ampihoarandramena	\N	0101000020E61000009D6340F67A21474044317903CC0C33C0	\N	\N	53	69	1
207	EEM Ankadinondry	\N	0101000020E61000007EE02A4F203C4740F99FFCDD3B0233C0	\N	\N	53	70	1
208	EEM Abela Martiora Soavinandriana	\N	0101000020E610000001DBC1887D5E4740C24F1C40BF2B33C0	\N	\N	54	71	1
209	EEM Ifanja Tsaramiakatra	\N	0101000020E610000024456458C5654740043C69E1B2DE32C0	\N	\N	54	71	1
210	EEM Santa Andrea Antoby	\N	0101000020E6100000D6C4025FD15347403B53E8BCC63E33C0	\N	\N	52	72	1
211	EEM Santa Jakoba Ambohibahoaka	\N	0101000020E6100000EF1B5F7B66454740A2276552434333C0	\N	\N	52	72	1
212	EEM Santa Tomasy Amberomanga	\N	0101000020E61000004792205C014F474041D3122BA33D33C0	\N	\N	52	72	1
213	EEM Amparaky	\N	0101000020E61000002D3F709527504740D61EF642014F33C0	\N	\N	52	72	1
214	EEM Santa Paoly Tsiroanomandidy	\N	0101000020E610000086C954C1A80647409561DC0DA2C532C0	\N	\N	55	73	1
215	EEM Antanambao	\N	0101000020E61000009F5A7D755518474048895DDBDBED32C0	\N	\N	55	74	1
216	EEM Soafiadanana	\N	0101000020E6100000D482177D05FF46408F71C5C5515933C0	\N	\N	55	73	1
217	EEM Antanisoa	\N	0101000020E6100000EFCA2E185C03474068942EFD4B8E32C0	\N	\N	55	73	1
218	EEM Antsahatavolo	\N	0101000020E6100000BF60376C5B0447401ADF1797AADC32C0	\N	\N	55	73	1
219	EEM Bemahatazana	\N	0101000020E61000004E44BFB67EFA46406281AFE8D60B33C0	\N	\N	55	73	1
220	EEM kiranomena	\N	0101000020E6100000A60BB1FA230647408AADA069894D32C0	\N	\N	55	73	1
221	Chapelle Militaire Anglican Ankadilalana	\N	0101000020E61000008DB7955E9BC34740EF6FD05E7DEC32C0	\N	\N	55	78	1
\.


--
-- Data for Name: horaire_culte; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.horaire_culte (id, jour, libelle, debut, fin, eglise_id) FROM stdin;
1	Dimanche	Culte principal	08:45:00	11:00:00	50
2	Dimanche	Culte principal	06:30:00	08:30:00	138
3	Dimanche	Culte princpal	09:30:00	11:30:00	138
4	Dimanche	Culte principal	08:00:00	10:00:00	2
5	Dimanche	Culte principal	09:15:00	11:30:00	42
6	Dimanche	1er dimanche du mois	08:00:00	10:30:00	42
\.


--
-- Data for Name: import_erreur; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.import_erreur (id, job_id, nom_fichier, table_cible, colonne, description, lignes, occurrences) FROM stdin;
\.


--
-- Data for Name: import_fichier; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.import_fichier (id, job_id, nom_fichier, table_cible, ordre, lignes_lues, lignes_creees) FROM stdin;
1	1	ACA data v1 - role.csv	role	1	7	0
2	1	ACA data v1 - type_ressource.csv	type_ressource	2	5	0
3	1	ACA data v1 - clerge.csv	clerge	3	87	0
4	1	ACA data v1 - diocèse.csv	diocese	4	1	0
5	1	ACA data v1 - region.csv	region	5	3	0
6	1	ACA data v1 - district.csv	district	6	13	0
7	1	ACA data v1 - paroisse.csv	paroisse	7	55	0
8	1	ACA data v1 - eglise.csv	eglise	8	221	0
9	1	ACA data v1 - ressource.csv	ressource	9	38	0
10	1	ACA data v1 - horaire_culte.csv	horaire_culte	10	6	0
11	1	ACA data v1 - photos.csv	photo	11	3	0
12	2	ACA data v1 - role.csv	role	1	7	6
13	2	ACA data v1 - type_ressource.csv	type_ressource	2	5	5
14	2	ACA data v1 - clerge.csv	clerge	3	87	87
15	2	ACA data v1 - diocèse.csv	diocese	4	1	1
16	2	ACA data v1 - region.csv	region	5	3	3
17	2	ACA data v1 - district.csv	district	6	13	13
18	2	ACA data v1 - paroisse.csv	paroisse	7	55	55
19	2	ACA data v1 - eglise.csv	eglise	8	221	221
20	2	ACA data v1 - ressource.csv	ressource	9	38	38
21	2	ACA data v1 - horaire_culte.csv	horaire_culte	10	6	6
22	2	ACA data v1 - photos.csv	photo	11	3	3
\.


--
-- Data for Name: import_job; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.import_job (id, statut, simulation, utilisateur_id, date_creation, date_debut, date_fin, lignes_lues, lignes_creees, nombre_erreurs, message) FROM stdin;
1	REUSSI	t	1	2026-12-15 21:07:56.805244	2026-12-15 21:07:56.836262	2026-12-15 21:07:56.936936	439	0	0	Simulation sans erreur : rien n'a été écrit.
2	REUSSI	f	1	2026-12-15 21:07:57.312598	2026-12-15 21:07:57.316647	2026-12-15 21:07:58.014792	439	438	0	438 ligne(s) créée(s).
\.


--
-- Data for Name: paroisse; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.paroisse (id, nom, carte_qgis, district_id, responsable_id, etat) FROM stdin;
1	AMBANIDIA	\N	1	3	1
2	AMBOHIMANGAKELY	\N	1	6	1
3	ANKADIEFAJORO	\N	1	7	1
4	MANOHISOA	\N	1	8	1
5	AMBATOHARANANA	\N	2	10	1
6	AMBOATANY	\N	2	13	1
7	AMBOHIMARINA	\N	2	9	1
8	ANTANETIBE	\N	2	11	1
9	BELANITRA	\N	2	12	1
10	MALAZA	\N	2	14	1
11	AMBATONDRAZAKA	\N	3	15	1
12	ANDREBA-GARA	\N	3	17	1
13	MAHATSINJO	\N	3	18	1
14	MORAMANGA	\N	3	19	1
15	AMBANITSENA	\N	4	21	1
16	ANKADIFOTSY	\N	4	22	1
17	AMBINANINDRANO	\N	5	25	1
18	AMBOHITSARA	\N	5	26	1
19	ANOSIBE AN’ALA	\N	5	28	1
20	FIADANANA	\N	5	30	1
21	MAHELA II	\N	5	31	1
22	ANATIHAZO	\N	6	32	1
23	ANJANAMINOVOLA	\N	6	33	1
24	ANOSIZATO	\N	6	34	1
25	ANTRAFONOMBY	\N	6	36	1
26	FIADANANA (ANOSIZATO)	\N	6	37	1
27	MORARANO	\N	6	38	1
28	ANKAZOMIRIOTRA	\N	7	43	1
29	ANTANIMENABE	\N	7	42	1
30	ANTSIRABE	\N	7	39	1
31	FARATSIHO	\N	7	40	1
32	FARAVOHITRA	\N	7	41	1
33	ARIVONIMAMO	\N	8	44	1
34	AVARATRANJOMA	\N	8	45	1
35	KATEDRALY	\N	9	47	1
36	AMPAHIMANGA	\N	10	57	1
37	ANJAZAFOHY	\N	10	50	1
38	ANKADINDRAVOLA	\N	10	51	1
39	ANKAZOBE	\N	10	52	1
40	IALANANA	\N	10	54	1
41	MAHITSY	\N	10	56	1
42	TSARAHONENANA	\N	10	58	1
43	AMBOLONTSANGANA	\N	11	59	1
44	MANARINTSOA	\N	11	60	1
45	MIANDRARIVO	\N	11	61	1
46	AVARADRANO	\N	11	62	1
47	AMBATOFOTSY	\N	12	68	1
48	AMBOHITRAIVO	\N	12	63	1
49	ANDRANONANAHARY	\N	12	67	1
50	AVARATRAKOLAHY	\N	12	65	1
51	RAMAINANDRO	\N	12	66	1
52	ANTOBY	\N	13	72	1
53	MAHASOLO	\N	13	69	1
54	SOAVINANDRINA	\N	13	71	1
55	TSIROANOMANDIDY	\N	13	73	1
\.


--
-- Data for Name: photo; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.photo (id, url, description, date_ajout, type_entite, entite_id) FROM stdin;
1	https://example.com/photos/eglise-centrale.jpg	Photo de l'Église Centrale	2026-11-16	eglise	1
2	https://example.com/photos/clerge-1.jpg	Photo du responsable	2026-11-16	clerge	2
3	https://example.com/photos/ecole.jpg	Photo de l'école paroissiale	2026-11-16	ressource	1
\.


--
-- Data for Name: region; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.region (id, nom, carte_qgis, diocese_id, responsable_id, etat) FROM stdin;
1	arsidikoneria afovoany	\N	1	45	1
2	arsidikoneria andrefana	\N	1	47	1
3	arsidiakoneria atsinanana	\N	1	\N	1
\.


--
-- Data for Name: ressource; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.ressource (id, nom, adresse, localisation, type_id, eglise_id, responsable_id, etat) FROM stdin;
1	COLLEGE ANGLICAN AVARATRAKOLAHY	Avaratrakolahy	\N	1	193	\N	1
2	COLLEGE ANGLICAN FARAVOHITRA	Faravohitra	\N	1	81	\N	1
3	COLLEGE ANGLICAN JEAN MARCEL RAMAINANDRO	Ramainandro	\N	1	197	\N	1
4	COLLEGE ANGLICAN REMI JOSEPH RABENIRINA	Anjazafohy	\N	1	146	\N	1
5	COLLEGE ST JEAN BAPTISTE ANJANAMINOVOLA/LYCEE ST JEAN BAPTISTE ANJANAMINOVOLA	Anjanaminovola	\N	1	107	\N	1
6	ECOLE PRIVEE ANGLICAN AMBATOLAHY LOVASOA	AMBATOLAHY LOVASOA	\N	1	168	\N	1
7	ECOLE PRIVEE ANGLICAN AMBATOMALAZA	Ambatomalaza-Talatanivolonondry	\N	1	6	\N	1
8	ECOLE PRIVEE ANGLICAN AMBOHITRAIVO	Ambohitraivo	\N	1	185	\N	1
9	ECOLE PRIVEE ANGLICAN AMBOLONTSANGANA	Ambolontsangana	\N	1	164	\N	1
10	ECOLE PRIVEE ANGLICAN AMBONDRONA	Ambondrona	\N	1	126	\N	1
11	ECOLE PRIVEE ANGLICAN IMANGA MANAMPISOA	Imanga Manampisoa	\N	1	190	\N	1
12	ECOLE PRIVEE ANGLICAN MIARINARIVOKELY	Miarinarivokely (Miandrarivo)	\N	1	175	\N	1
13	ECOLE PRIVEE ANGLICAN MIARINKOFENO	Miarinkofeno	\N	1	186	\N	1
14	ECOLE PRIVEE ANGLICAN TSARAFARITRA	Tsarafaritra (Faratsiho)	\N	1	127	\N	1
15	ECOLE PRIVEE ANGLICAN TSARAMIAKATRA	Tsaramiakatra (Soavinandrina)	\N	1	209	\N	1
16	ECOLE PRIVEE ANGLICAN ANKADIEFAJORO	ankadiefajoro	\N	1	\N	\N	1
17	KASMAR BEMASOANDRO	Bemasoandro Mahitsy	\N	\N	157	\N	1
18	LYCEE ALBERT RAKOTO RATSIMAMANGA	Antrafonomby	\N	1	110	\N	1
19	LYCEE LA DESTINEE SOAVINANDRIANA	Soavinandriana	\N	1	208	\N	1
20	LYCEE PRIVEE MAC MAHON FARATSIHO	Faratsiho	\N	1	125	\N	1
21	Lycée Seth Ephraim Randrianovona Antanetibe Zazamanga	Antanetibe Zazamanga	\N	1	22	\N	1
22	LYSLA-LYCEE SAINT LAURENT AMBOHIMANORO	AMBOHIMANORO	\N	1	138	77	1
23	SATMA-SEKOLY ANGLIKANA TRINITE MASINA AVARATRANJOMA	AVARATRANJOMA	\N	1	137	\N	1
24	ST JEAN AMBOHIMANGAKELY	AMBOHIMANGAKELY	\N	1	3	\N	1
25	TOBY KANA	ANOSIBE AN’ALA	\N	3	76	\N	1
26	EVECHE AMBOHIMANORO	AMBOHIMANORO	\N	\N	\N	\N	1
27	IFLA IAVOAMBONY	IAVOAMBONY	\N	\N	\N	14	1
28	IAFTDC/FOFIA AMBATONDRAKOTO	AMBATONDRAKOTO	\N	\N	\N	5	1
29	AKANY TAFITA SAHASOA	ANOSIBE	\N	5	\N	\N	1
30	AKANY FAMONJENA	AMBOHIDRATRIMO	\N	5	\N	\N	1
31	DISPENSAIRE TSINJOHASINA	AMBOHIDRATRIMO	\N	2	156	\N	1
32	COUVENT HASINA	AMBOHIDRATRIMO	\N	4	156	\N	1
33	KOLEJY TEOLOJIKA SANTA PAOLY AMBATOHARANANA	AMBATOHARANANA	\N	\N	13	10	1
34	MOZEA SANTA PAOLY AMBATOHARANANA	AMBATOHARANANA	\N	\N	13	10	1
35	TOBY MADERA AMBONDRONA	FARATSIHO	\N	3	126	\N	1
36	TOBY SOAVINANDRIANA SY AKANY NY AKANIKO	\N	\N	3	208	\N	1
37	KIANGARA	\N	\N	\N	\N	\N	1
38	TOBY AVARATRAKOLAHY	\N	\N	3	193	\N	1
\.


--
-- Data for Name: role; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.role (id, nom, niveau, description) FROM stdin;
1	Évêque	1	Responsable d'un diocèse
2	Archidiacre	2	Responsable d'une région
3	Doyen	3	Responsable d'un district
4	Presbytère	4	Responsable d'une paroisse
5	Katekista	5	Responsable d'une église
6	Diacre	6	\N
7	Responsable	7	\N
\.


--
-- Data for Name: spatial_ref_sys; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.spatial_ref_sys (srid, auth_name, auth_srid, srtext, proj4text) FROM stdin;
\.


--
-- Data for Name: type_ressource; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.type_ressource (id, nom) FROM stdin;
1	École
2	Centre de santé
3	Toby
4	Couvent
5	akany
\.


--
-- Data for Name: utilisateur; Type: TABLE DATA; Schema: public; Owner: -
--

COPY public.utilisateur (id, nom_utilisateur, mot_de_passe, actif, clerge_id) FROM stdin;
1	admin.import	$2a$10$6t16IiXI21pL4UUOraJXxuq4HgppB/W8DqwZnZt6CiBYFeIHwViEO	t	1
\.


--
-- Data for Name: geocode_settings; Type: TABLE DATA; Schema: tiger; Owner: -
--

COPY tiger.geocode_settings (name, setting, unit, category, short_desc) FROM stdin;
\.


--
-- Data for Name: pagc_gaz; Type: TABLE DATA; Schema: tiger; Owner: -
--

COPY tiger.pagc_gaz (id, seq, word, stdword, token, is_custom) FROM stdin;
\.


--
-- Data for Name: pagc_lex; Type: TABLE DATA; Schema: tiger; Owner: -
--

COPY tiger.pagc_lex (id, seq, word, stdword, token, is_custom) FROM stdin;
\.


--
-- Data for Name: pagc_rules; Type: TABLE DATA; Schema: tiger; Owner: -
--

COPY tiger.pagc_rules (id, rule, is_custom) FROM stdin;
\.


--
-- Data for Name: topology; Type: TABLE DATA; Schema: topology; Owner: -
--

COPY topology.topology (id, name, srid, "precision", hasz) FROM stdin;
\.


--
-- Data for Name: layer; Type: TABLE DATA; Schema: topology; Owner: -
--

COPY topology.layer (topology_id, layer_id, schema_name, table_name, feature_column, feature_type, level, child_id) FROM stdin;
\.


--
-- Name: clerge_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.clerge_id_seq', 88, true);


--
-- Name: contribution_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.contribution_id_seq', 1, false);


--
-- Name: diocese_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.diocese_id_seq', 1, true);


--
-- Name: district_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.district_id_seq', 13, true);


--
-- Name: eglise_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.eglise_id_seq', 221, true);


--
-- Name: horaire_culte_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.horaire_culte_id_seq', 6, true);


--
-- Name: import_erreur_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.import_erreur_id_seq', 1, false);


--
-- Name: import_fichier_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.import_fichier_id_seq', 22, true);


--
-- Name: import_job_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.import_job_id_seq', 2, true);


--
-- Name: paroisse_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.paroisse_id_seq', 55, true);


--
-- Name: photo_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.photo_id_seq', 3, true);


--
-- Name: region_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.region_id_seq', 3, true);


--
-- Name: ressource_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.ressource_id_seq', 38, true);


--
-- Name: role_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.role_id_seq', 7, true);


--
-- Name: type_ressource_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.type_ressource_id_seq', 5, true);


--
-- Name: utilisateur_id_seq; Type: SEQUENCE SET; Schema: public; Owner: -
--

SELECT pg_catalog.setval('public.utilisateur_id_seq', 1, true);


--
-- Name: topology_id_seq; Type: SEQUENCE SET; Schema: topology; Owner: -
--

SELECT pg_catalog.setval('topology.topology_id_seq', 1, false);


--
-- Name: clerge clerge_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.clerge
    ADD CONSTRAINT clerge_pkey PRIMARY KEY (id);


--
-- Name: contribution contribution_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contribution
    ADD CONSTRAINT contribution_pkey PRIMARY KEY (id);


--
-- Name: diocese diocese_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diocese
    ADD CONSTRAINT diocese_pkey PRIMARY KEY (id);


--
-- Name: district district_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.district
    ADD CONSTRAINT district_pkey PRIMARY KEY (id);


--
-- Name: eglise eglise_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eglise
    ADD CONSTRAINT eglise_pkey PRIMARY KEY (id);


--
-- Name: horaire_culte horaire_culte_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.horaire_culte
    ADD CONSTRAINT horaire_culte_pkey PRIMARY KEY (id);


--
-- Name: import_erreur import_erreur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_erreur
    ADD CONSTRAINT import_erreur_pkey PRIMARY KEY (id);


--
-- Name: import_fichier import_fichier_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_fichier
    ADD CONSTRAINT import_fichier_pkey PRIMARY KEY (id);


--
-- Name: import_job import_job_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_job
    ADD CONSTRAINT import_job_pkey PRIMARY KEY (id);


--
-- Name: paroisse paroisse_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paroisse
    ADD CONSTRAINT paroisse_pkey PRIMARY KEY (id);


--
-- Name: photo photo_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.photo
    ADD CONSTRAINT photo_pkey PRIMARY KEY (id);


--
-- Name: region region_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.region
    ADD CONSTRAINT region_pkey PRIMARY KEY (id);


--
-- Name: ressource ressource_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ressource
    ADD CONSTRAINT ressource_pkey PRIMARY KEY (id);


--
-- Name: role role_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.role
    ADD CONSTRAINT role_pkey PRIMARY KEY (id);


--
-- Name: type_ressource type_ressource_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.type_ressource
    ADD CONSTRAINT type_ressource_pkey PRIMARY KEY (id);


--
-- Name: import_erreur uk_import_erreur; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_erreur
    ADD CONSTRAINT uk_import_erreur UNIQUE NULLS NOT DISTINCT (job_id, nom_fichier, colonne, description);


--
-- Name: role uk_role_niveau; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.role
    ADD CONSTRAINT uk_role_niveau UNIQUE (niveau);


--
-- Name: utilisateur utilisateur_clerge_id_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.utilisateur
    ADD CONSTRAINT utilisateur_clerge_id_key UNIQUE (clerge_id);


--
-- Name: utilisateur utilisateur_nom_utilisateur_key; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.utilisateur
    ADD CONSTRAINT utilisateur_nom_utilisateur_key UNIQUE (nom_utilisateur);


--
-- Name: utilisateur utilisateur_pkey; Type: CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.utilisateur
    ADD CONSTRAINT utilisateur_pkey PRIMARY KEY (id);


--
-- Name: idx_contribution_entite; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_contribution_entite ON public.contribution USING btree (type_entite, entite_id);


--
-- Name: idx_diocese_carte_qgis; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_diocese_carte_qgis ON public.diocese USING gist (carte_qgis);


--
-- Name: idx_diocese_responsable_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_diocese_responsable_actif ON public.diocese USING btree (responsable_id) WHERE (etat = 1);


--
-- Name: idx_district_carte_qgis; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_district_carte_qgis ON public.district USING gist (carte_qgis);


--
-- Name: idx_district_region; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_district_region ON public.district USING btree (region_id);


--
-- Name: idx_district_responsable_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_district_responsable_actif ON public.district USING btree (responsable_id) WHERE (etat = 1);


--
-- Name: idx_eglise_localisation; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eglise_localisation ON public.eglise USING gist (localisation);


--
-- Name: idx_eglise_paroisse; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eglise_paroisse ON public.eglise USING btree (paroisse_id);


--
-- Name: idx_eglise_responsable_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_eglise_responsable_actif ON public.eglise USING btree (responsable_id) WHERE (etat = 1);


--
-- Name: idx_import_erreur_job; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_import_erreur_job ON public.import_erreur USING btree (job_id);


--
-- Name: idx_import_fichier_job; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_import_fichier_job ON public.import_fichier USING btree (job_id);


--
-- Name: idx_import_job_date_creation; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_import_job_date_creation ON public.import_job USING btree (date_creation DESC);


--
-- Name: idx_paroisse_carte_qgis; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_paroisse_carte_qgis ON public.paroisse USING gist (carte_qgis);


--
-- Name: idx_paroisse_district; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_paroisse_district ON public.paroisse USING btree (district_id);


--
-- Name: idx_paroisse_responsable_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_paroisse_responsable_actif ON public.paroisse USING btree (responsable_id) WHERE (etat = 1);


--
-- Name: idx_photo_entite; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_photo_entite ON public.photo USING btree (type_entite, entite_id);


--
-- Name: idx_region_carte_qgis; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_region_carte_qgis ON public.region USING gist (carte_qgis);


--
-- Name: idx_region_diocese; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_region_diocese ON public.region USING btree (diocese_id);


--
-- Name: idx_region_responsable_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_region_responsable_actif ON public.region USING btree (responsable_id) WHERE (etat = 1);


--
-- Name: idx_ressource_eglise; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_ressource_eglise ON public.ressource USING btree (eglise_id);


--
-- Name: idx_ressource_responsable_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE INDEX idx_ressource_responsable_actif ON public.ressource USING btree (responsable_id) WHERE (etat = 1);


--
-- Name: uk_import_job_actif; Type: INDEX; Schema: public; Owner: -
--

CREATE UNIQUE INDEX uk_import_job_actif ON public.import_job USING btree ((true)) WHERE ((statut)::text = ANY ((ARRAY['EN_ATTENTE'::character varying, 'EN_COURS'::character varying])::text[]));


--
-- Name: clerge fk_clerge_role; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.clerge
    ADD CONSTRAINT fk_clerge_role FOREIGN KEY (role_id) REFERENCES public.role(id);


--
-- Name: contribution fk_contribution_utilisateur; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contribution
    ADD CONSTRAINT fk_contribution_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES public.utilisateur(id);


--
-- Name: contribution fk_contribution_validateur; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.contribution
    ADD CONSTRAINT fk_contribution_validateur FOREIGN KEY (validateur_id) REFERENCES public.utilisateur(id);


--
-- Name: diocese fk_diocese_responsable; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.diocese
    ADD CONSTRAINT fk_diocese_responsable FOREIGN KEY (responsable_id) REFERENCES public.clerge(id);


--
-- Name: district fk_district_region; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.district
    ADD CONSTRAINT fk_district_region FOREIGN KEY (region_id) REFERENCES public.region(id) ON DELETE CASCADE;


--
-- Name: district fk_district_responsable; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.district
    ADD CONSTRAINT fk_district_responsable FOREIGN KEY (responsable_id) REFERENCES public.clerge(id);


--
-- Name: eglise fk_eglise_paroisse; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eglise
    ADD CONSTRAINT fk_eglise_paroisse FOREIGN KEY (paroisse_id) REFERENCES public.paroisse(id) ON DELETE CASCADE;


--
-- Name: eglise fk_eglise_responsable; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.eglise
    ADD CONSTRAINT fk_eglise_responsable FOREIGN KEY (responsable_id) REFERENCES public.clerge(id);


--
-- Name: horaire_culte fk_horaire_eglise; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.horaire_culte
    ADD CONSTRAINT fk_horaire_eglise FOREIGN KEY (eglise_id) REFERENCES public.eglise(id) ON DELETE CASCADE;


--
-- Name: import_erreur fk_import_erreur_job; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_erreur
    ADD CONSTRAINT fk_import_erreur_job FOREIGN KEY (job_id) REFERENCES public.import_job(id) ON DELETE CASCADE;


--
-- Name: import_fichier fk_import_fichier_job; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_fichier
    ADD CONSTRAINT fk_import_fichier_job FOREIGN KEY (job_id) REFERENCES public.import_job(id) ON DELETE CASCADE;


--
-- Name: import_job fk_import_job_utilisateur; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.import_job
    ADD CONSTRAINT fk_import_job_utilisateur FOREIGN KEY (utilisateur_id) REFERENCES public.utilisateur(id);


--
-- Name: paroisse fk_paroisse_district; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paroisse
    ADD CONSTRAINT fk_paroisse_district FOREIGN KEY (district_id) REFERENCES public.district(id) ON DELETE CASCADE;


--
-- Name: paroisse fk_paroisse_responsable; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.paroisse
    ADD CONSTRAINT fk_paroisse_responsable FOREIGN KEY (responsable_id) REFERENCES public.clerge(id);


--
-- Name: region fk_region_diocese; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.region
    ADD CONSTRAINT fk_region_diocese FOREIGN KEY (diocese_id) REFERENCES public.diocese(id) ON DELETE CASCADE;


--
-- Name: region fk_region_responsable; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.region
    ADD CONSTRAINT fk_region_responsable FOREIGN KEY (responsable_id) REFERENCES public.clerge(id);


--
-- Name: ressource fk_ressource_eglise; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ressource
    ADD CONSTRAINT fk_ressource_eglise FOREIGN KEY (eglise_id) REFERENCES public.eglise(id) ON DELETE CASCADE;


--
-- Name: ressource fk_ressource_responsable; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ressource
    ADD CONSTRAINT fk_ressource_responsable FOREIGN KEY (responsable_id) REFERENCES public.clerge(id);


--
-- Name: ressource fk_ressource_type; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.ressource
    ADD CONSTRAINT fk_ressource_type FOREIGN KEY (type_id) REFERENCES public.type_ressource(id);


--
-- Name: utilisateur fk_utilisateur_clerge; Type: FK CONSTRAINT; Schema: public; Owner: -
--

ALTER TABLE ONLY public.utilisateur
    ADD CONSTRAINT fk_utilisateur_clerge FOREIGN KEY (clerge_id) REFERENCES public.clerge(id);


--
-- PostgreSQL database dump complete
--

\unrestrict AdqMrB9Oifd84JZlZpIL5c7e6rShcg5ilquiRWTSP9y397KCb4wjwdioPRmhBNP

