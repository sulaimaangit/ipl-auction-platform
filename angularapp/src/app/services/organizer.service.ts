import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Player } from '../../models/player.model';
import { API_URL } from '../api';

@Injectable({ providedIn: 'root' })
export class OrganizerService {
  private readonly http = inject(HttpClient);

  /** Sells a player at the base price, without an auction. */
  assignPlayerToTeam(teamId: number, playerId: number): Observable<Player> {
    return this.http.post<Player>(`${API_URL}/organizer/assign-player/${teamId}/${playerId}`, null);
  }

  releasePlayerFromTeam(playerId: number): Observable<Player> {
    return this.http.put<Player>(`${API_URL}/organizer/release-player/${playerId}`, null);
  }
}
