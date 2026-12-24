import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Player } from '../../models/player.model';
import { Team } from '../../models/team.model';
import { API_URL } from '../api';

@Injectable({ providedIn: 'root' })
export class OrganizerService {
  private readonly http = inject(HttpClient);

  /** @param category a player category, or "All" */
  getUnsoldPlayers(category = 'All'): Observable<Player[]> {
    return this.http.get<Player[]>(`${API_URL}/organizer/unsold-players`, { params: { category } });
  }

  assignPlayerToTeam(teamId: number, playerId: number): Observable<Player> {
    return this.http.post<Player>(`${API_URL}/organizer/assign-player/${teamId}/${playerId}`, null);
  }

  releasePlayerFromTeam(playerId: number): Observable<Player> {
    return this.http.put<Player>(`${API_URL}/organizer/release-player/${playerId}`, null);
  }

  getAllTeams(): Observable<Team[]> {
    return this.http.get<Team[]>(`${API_URL}/organizer/team-list`);
  }

  getPlayersByTeamId(teamId: number): Observable<Player[]> {
    return this.http.get<Player[]>(`${API_URL}/organizer/player-list/${teamId}`);
  }
}
