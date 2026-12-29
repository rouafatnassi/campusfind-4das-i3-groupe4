import { Component, OnDestroy, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Session } from '../core/session';
import { SERVICES } from '../core/services';
import { Icone } from '../components/icone';

interface Annonce { code: string; service: string; texte: string; lieu: string; heure: string; }

/** Landing page publique de CampusFind. */
@Component({
  selector: 'app-accueil',
  imports: [RouterLink, Icone],
  template: `
    <header class="nav">
      <div class="conteneur nav-int">
        <a routerLink="/" class="logo"><span class="logo-icone"></span> CampusFind</a>
        <nav aria-label="Sections">
          <a href="#services">Services</a>
          <a href="#fonctionnement">Comment ça marche</a>
        </nav>
        @if (session.id()) {
          <a class="bouton" routerLink="/app">Ouvrir mon espace</a>
        } @else {
          <a class="bouton sec" routerLink="/inscription">S'inscrire</a>
          <a class="bouton" routerLink="/connexion">Se connecter</a>
        }
      </div>
    </header>

    <main>
      <!-- ================= HERO ================= -->
      <section class="hero">
        <div class="conteneur hero-int">
          <div class="hero-texte">
            <h1>Tout le campus, au même endroit.</h1>
            <p class="intro">
              Révisez en groupe, réservez une salle, retrouvez un objet perdu ou signalez une panne :
              CampusFind réunit la vie étudiante dans une seule application, avec un seul compte.
            </p>
            <div class="actions">
              <a class="bouton grand" routerLink="/connexion">Se connecter</a>
              <a class="bouton sec grand" href="#services">Découvrir les services</a>
            </div>
          </div>

          <!-- Panneau d'affichage du campus : un evenement par service, a sa couleur -->
          <div class="panneau" role="img" aria-label="Exemple d'activité sur le campus aujourd'hui">
            <div class="panneau-tete">
              <span>Sur le campus aujourd'hui</span>
              <span class="horloge">{{ heure() }}</span>
            </div>
            @for (a of annonces; track a.texte; let i = $index) {
              <div class="annonce" [class]="'annonce ' + a.code" [style.animation-delay.ms]="200 + i * 120">
                <span class="ligne"></span>
                <div class="annonce-corps">
                  <span class="annonce-service">{{ a.service }}</span>
                  <b>{{ a.texte }}</b>
                </div>
                <div class="annonce-lieu"><span>{{ a.lieu }}</span><span>{{ a.heure }}</span></div>
              </div>
            }
          </div>
        </div>
      </section>

      <!-- ================= SERVICES ================= -->
      <section class="section" id="services">
        <div class="conteneur">
          <div class="section-tete">
            <h2>Sept services, un seul compte</h2>
            <p>Chaque service a sa couleur. Vous la retrouvez partout dans l'application, comme une ligne sur un plan du campus.</p>
          </div>
          <div class="services">
            @for (s of services; track s.code) {
              <article class="service" [class]="'service ' + s.code">
                <span class="service-icone"><app-icone [nom]="s.icone" [taille]="22" /></span>
                <div>
                  <h3>{{ s.nom }}</h3>
                  <p>{{ s.description }}</p>
                </div>
              </article>
            }
          </div>
        </div>
      </section>

      <!-- ================= FONCTIONNEMENT (vraie sequence) ================= -->
      <section class="section fond" id="fonctionnement">
        <div class="conteneur">
          <div class="section-tete">
            <h2>Prêt en trois étapes</h2>
          </div>
          <ol class="etapes">
            <li>
              <span class="num">1</span>
              <h3>Connectez-vous</h3>
              <p>Utilisez votre identifiant universitaire. Une seule connexion donne accès à tous les services.</p>
            </li>
            <li>
              <span class="num">2</span>
              <h3>Choisissez un service</h3>
              <p>Rejoignez un groupe de révision, réservez une salle ou publiez une annonce depuis le menu.</p>
            </li>
            <li>
              <span class="num">3</span>
              <h3>Restez informé</h3>
              <p>Une demande acceptée, une séance planifiée, un objet retrouvé : vous êtes prévenu au bon moment.</p>
            </li>
          </ol>
        </div>
      </section>

      <!-- ================= APPEL A L'ACTION ================= -->
      <section class="cta">
        <div class="conteneur cta-int">
          <div>
            <h2>Votre prochaine séance de révision commence ici.</h2>
            <p>Connectez-vous et rejoignez un groupe d'étude de votre matière.</p>
          </div>
          <a class="bouton jaune grand" routerLink="/connexion">Se connecter</a>
        </div>
      </section>
    </main>

    <footer class="pied">
      <div class="conteneur pied-int">
        <div>
          <a routerLink="/" class="logo"><span class="logo-icone"></span> CampusFind</a>
          <p>Projet Architecture Web Distribuée 2026-2027, groupe 4.</p>
        </div>
        <nav aria-label="Liens de pied de page">
          <a href="#services">Services</a>
          <a routerLink="/connexion">Connexion</a>
          <a routerLink="/kit-ui">Kit UI de l'équipe</a>
        </nav>
      </div>
    </footer>
  `,
  styles: [`
    :host { display: block; background: var(--surface); }
    .conteneur { max-width: 1160px; margin: 0 auto; padding: 0 28px; }

    /* Navigation */
    .nav { position: sticky; top: 0; z-index: 30; background: rgba(255, 255, 255, .9); backdrop-filter: blur(10px); border-bottom: 1px solid var(--bord); }
    .nav-int { display: flex; align-items: center; gap: 32px; height: 68px; }
    .nav nav { display: flex; gap: 26px; flex: 1; }
    .nav nav a { color: var(--texte-2); font-weight: 700; }
    .nav nav a:hover { color: var(--encre); text-decoration: none; }

    .bouton.grand { padding: 14px 22px; font-size: 16px; }
    .bouton.jaune { background: var(--signal); border-color: var(--signal); color: var(--encre); }
    .bouton.jaune:hover { background: #FFD266; border-color: #FFD266; }

    /* Hero */
    .hero { padding: 76px 0 84px; background: linear-gradient(var(--surface), var(--fond)); border-bottom: 1px solid var(--bord); }
    .hero-int { display: grid; grid-template-columns: 1.05fr 1fr; gap: 64px; align-items: center; }
    h1 { font-size: clamp(40px, 5.4vw, 64px); font-weight: 800; line-height: 1.02; letter-spacing: -0.035em; margin: 0 0 22px; max-width: 12ch; }
    .intro { font-size: 18px; line-height: 1.6; color: var(--texte-2); max-width: 52ch; margin-bottom: 30px; }
    .actions { display: flex; flex-wrap: wrap; gap: 12px; }

    /* Panneau d'affichage */
    .panneau { background: var(--encre); color: #fff; border-radius: var(--rayon-l); padding: 8px 0 10px; box-shadow: var(--ombre-l); }
    .panneau-tete { display: flex; justify-content: space-between; align-items: baseline; padding: 16px 24px 14px; border-bottom: 1px solid rgba(255, 255, 255, .12); font-weight: 700; color: #C9D3E6; }
    .horloge { font: 700 26px/1 var(--police-titre); color: var(--signal); font-variant-numeric: tabular-nums; }
    .annonce { display: grid; grid-template-columns: 5px 1fr auto; gap: 16px; align-items: center; padding: 15px 24px; border-bottom: 1px solid rgba(255, 255, 255, .08); animation: arrivee .5s ease-out both; }
    .annonce:last-child { border-bottom: 0; }
    .ligne { align-self: stretch; border-radius: 3px; background: var(--service); }
    .annonce-corps { display: flex; flex-direction: column; min-width: 0; }
    .annonce-service { font-size: 13px; font-weight: 700; color: color-mix(in srgb, var(--service) 55%, white); }
    .annonce-corps b { font-weight: 700; line-height: 1.35; }
    .annonce-lieu { display: flex; flex-direction: column; align-items: flex-end; font-size: 13px; color: #AEB9CE; text-align: right; }
    .annonce-lieu span:last-child { color: #fff; font-weight: 700; font-variant-numeric: tabular-nums; }
    @keyframes arrivee { from { opacity: 0; transform: translateX(14px); } to { opacity: 1; transform: none; } }

    /* Sections */
    .section { padding: 88px 0; }
    .section.fond { background: var(--fond); border-top: 1px solid var(--bord); border-bottom: 1px solid var(--bord); }
    .section-tete { max-width: 640px; margin-bottom: 40px; }
    .section-tete h2 { font-size: clamp(28px, 3.2vw, 38px); font-weight: 800; letter-spacing: -0.025em; margin-bottom: 12px; }
    .section-tete p { font-size: 17px; color: var(--texte-2); }

    /* Annuaire des services (style plan de campus : lignes, pas de cartes) */
    .services { display: grid; grid-template-columns: 1fr 1fr; column-gap: 56px; }
    .service { display: flex; gap: 18px; padding: 22px 0; border-top: 1px solid var(--bord); }
    .service-icone { width: 44px; height: 44px; border-radius: 10px; display: grid; place-items: center; color: var(--service); background: var(--service-clair); box-shadow: inset 4px 0 0 var(--service); flex-shrink: 0; }
    .service h3 { margin: 0 0 4px; font-size: 18px; }
    .service p { margin: 0; color: var(--texte-2); }

    /* Etapes */
    .etapes { list-style: none; padding: 0; margin: 0; display: grid; grid-template-columns: repeat(3, 1fr); gap: 32px; }
    .etapes li { border-top: 3px solid var(--encre); padding-top: 18px; }
    .num { font: 800 44px/1 var(--police-titre); color: var(--encre); }
    .etapes h3 { font-size: 19px; margin: 14px 0 6px; }
    .etapes p { color: var(--texte-2); margin: 0; }

    /* Appel a l'action */
    .cta { background: var(--encre); color: #fff; padding: 64px 0; }
    .cta-int { display: flex; justify-content: space-between; align-items: center; gap: 32px; }
    .cta h2 { color: #fff; font-size: clamp(26px, 3vw, 34px); font-weight: 800; letter-spacing: -0.02em; margin-bottom: 8px; max-width: 22ch; }
    .cta p { color: #C9D3E6; margin: 0; font-size: 17px; }

    /* Pied de page */
    .pied { padding: 40px 0; border-top: 1px solid var(--bord); }
    .pied-int { display: flex; justify-content: space-between; align-items: flex-start; gap: 24px; }
    .pied p { color: var(--muet); margin: 12px 0 0; font-size: 14px; }
    .pied nav { display: flex; gap: 22px; }
    .pied nav a { color: var(--texte-2); }

    @media (max-width: 900px) {
      .nav nav { display: none; }
      .nav-int { justify-content: space-between; }
      .hero { padding: 48px 0 56px; }
      .hero-int, .services, .etapes { grid-template-columns: 1fr; }
      .hero-int { gap: 40px; }
      .cta-int, .pied-int { flex-direction: column; align-items: flex-start; }
      .annonce { padding: 13px 18px; gap: 12px; }
    }
  `]
})
export class AccueilPage implements OnDestroy {
  session = inject(Session);
  services = SERVICES;
  heure = signal(this.maintenant());
  private minuteur = setInterval(() => this.heure.set(this.maintenant()), 15000);

  annonces: Annonce[] = [
    { code: 'ms5', service: 'Study Community', texte: 'Java et Spring : séance de révision', lieu: 'Salle B-204', heure: '14:00' },
    { code: 'ms2', service: "Réservation d'espaces", texte: 'Salle C-112 libre pour travailler', lieu: 'Bloc C', heure: "jusqu'à 16:00" },
    { code: 'ms3', service: 'Objets trouvés', texte: 'Carte étudiante trouvée', lieu: 'Cafétéria', heure: '09:40' },
    { code: 'ms6', service: 'Signalements', texte: 'Wi-Fi du bloc E : intervention en cours', lieu: 'Bloc E', heure: '10:15' },
    { code: 'ms4', service: 'Expression étudiante', texte: 'Le club Robotique ouvre son hackathon', lieu: 'Club Robotique', heure: '11:02' }
  ];

  private maintenant() {
    return new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
  }

  ngOnDestroy() { clearInterval(this.minuteur); }
}
