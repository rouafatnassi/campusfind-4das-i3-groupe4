import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Ui } from '../core/ui';
import { libelle } from '../core/labels';

interface QueueInfo { name: string; messages: number; messages_ready: number; consumers: number; durable: boolean; }
interface RabbitMessage { routing_key: string; payload: string; }
interface Evenement { eventType?: string; recipientId?: string; title?: string; message?: string; resourceId?: number; occurredAt?: string; }

/**
 * Test de la communication asynchrone (atelier RabbitMQ).
 * Lecture de la queue via l'API HTTP de RabbitMQ Management, a travers le proxy Angular /rabbitmq-api.
 * Les messages sont lus SANS etre retires de la queue (ackmode ack_requeue_true).
 */
@Component({
  selector: 'app-rabbitmq',
  template: `
    <div class="entete">
      <div>
        <h1>Communication asynchrone · RabbitMQ</h1>
        <p class="muet">Chaque action (rejoindre un groupe, écrire un message, planifier, modifier ou annuler une séance…)
          publie un événement JSON dans <code>{{ queue }}</code>. Le Notification Service n'existe pas encore : les messages
          restent donc <b>en attente (Ready)</b>, comme à l'étape 4 du TP.</p>
      </div>
      <a class="bouton sec" href="http://localhost:15672" target="_blank" rel="noopener">Ouvrir RabbitMQ Management</a>
    </div>

    <div class="stats">
      @if (info(); as q) {
        <div class="carte stat"><b>{{ q.messages_ready }}</b><span>messages en attente (Ready)</span></div>
        <div class="carte stat"><b>{{ q.consumers }}</b><span>consommateurs</span></div>
        <div class="carte stat"><b>{{ q.durable ? 'Oui' : 'Non' }}</b><span>queue durable</span></div>
      } @else {
        <div class="carte alerte">{{ erreur() || 'La queue n’existe pas encore : démarrez Study Community (elle est créée au premier envoi).' }}</div>
      }
    </div>

    <div class="boutons-ligne">
      <button (click)="charger()">Actualiser</button>
      <button class="sec" (click)="lire()">Lire les 20 premiers messages</button>
      <button class="danger" (click)="vider()">Vider la queue</button>
    </div>

    @for (m of messages(); track $index) {
      @let e = evt(m.payload);
      <article class="carte evenement">
        <div class="groupe-haut">
          <span class="etiquette">{{ e.eventType }}</span>
          <small class="muet">pour <b>{{ e.recipientId }}</b> · ressource #{{ e.resourceId }} · {{ e.occurredAt }}</small>
        </div>
        <b>{{ e.title }}</b>
        <p>{{ e.message }}</p>
        <details><summary>JSON brut</summary><pre>{{ m.payload }}</pre></details>
      </article>
    }
  `
})
export class RabbitPage implements OnInit {
  private http = inject(HttpClient);
  private ui = inject(Ui);
  queue = 'notifications.queue';
  private url = `/rabbitmq-api/api/queues/%2F/${this.queue}`;
  info = signal<QueueInfo | null>(null);
  messages = signal<RabbitMessage[]>([]);
  erreur = signal('');
  libelle = libelle;

  ngOnInit() { this.charger(); }

  charger() {
    this.http.get<QueueInfo>(this.url).subscribe({
      next: q => { this.info.set(q); this.erreur.set(''); },
      error: e => {
        this.info.set(null);
        this.erreur.set(e.status === 404 ? '' : 'RabbitMQ Management injoignable sur http://localhost:15672 (code ' + e.status + ').');
      }
    });
  }

  lire() {
    this.http.post<RabbitMessage[]>(`${this.url}/get`, { count: 20, ackmode: 'ack_requeue_true', encoding: 'auto' })
      .subscribe({ next: l => { this.messages.set(l); this.charger(); if (!l.length) this.ui.toast('La queue est vide'); }, error: () => {} });
  }

  vider() {
    this.http.delete(`${this.url}/contents`).subscribe({
      next: () => { this.messages.set([]); this.ui.toast('Queue vidée'); this.charger(); }, error: () => {}
    });
  }

  evt(payload: string): Evenement {
    try { return JSON.parse(payload) as Evenement; } catch { return { message: payload }; }
  }
}
