import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { Player, PlayerDetails } from '../../models/player.model';
import { SquadLimits, Team, TeamDetails } from '../../models/team.model';
import { Role, User, UserDetails } from '../../models/user.model';
import { API_URL } from '../api';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);

  getTeams(): Observable<Team[]> {
    return this.http.get<Team[]>(`${API_URL}/team`);
  }

  getSquadLimits(): Observable<SquadLimits> {
    return this.http.get<SquadLimits>(`${API_URL}/team/limits`);
  }

  /** Creates the team when there is no id yet. */
  saveTeam(id: number | null, team: TeamDetails): Observable<Team> {
    return id === null
      ? this.http.post<Team>(`${API_URL}/team`, team)
      : this.http.put<Team>(`${API_URL}/team/${id}`, team);
  }

  /** Changes all teams, or none when one of them has already spent more. */
  setBudgetOfAllTeams(maximumBudget: number): Observable<Team[]> {
    return this.http.put<Team[]>(`${API_URL}/team/budget`, { maximumBudget });
  }

  deleteTeam(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/team/${id}`);
  }

  getPlayers(): Observable<Player[]> {
    return this.http.get<Player[]>(`${API_URL}/player`);
  }

  /** Creates the player when there is no id yet. */
  savePlayer(id: number | null, player: PlayerDetails): Observable<Player> {
    return id === null
      ? this.http.post<Player>(`${API_URL}/player`, player)
      : this.http.put<Player>(`${API_URL}/player/${id}`, player);
  }

  /** Adds all of them, or none when something is wrong. */
  importPlayers(players: PlayerDetails[]): Observable<Player[]> {
    return this.http.post<Player[]>(`${API_URL}/player/import`, { players });
  }

  deletePlayer(id: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/player/${id}`);
  }

  getUsers(): Observable<User[]> {
    return this.http.get<User[]>(`${API_URL}/user`);
  }

  updateUserDetails(userId: number, details: UserDetails): Observable<User> {
    return this.http.put<User>(`${API_URL}/user/${userId}/profile`, details);
  }

  updateAccess(userId: number, role: Role, teamId: number | null): Observable<User> {
    return this.http.put<User>(`${API_URL}/user/${userId}/access`, { role, teamId });
  }

  /** Also logs the user out everywhere. */
  resetPassword(userId: number, newPassword: string): Observable<void> {
    return this.http.put<void>(`${API_URL}/user/${userId}/password`, { newPassword });
  }

  setActive(userId: number, active: boolean): Observable<User> {
    return this.http.put<User>(`${API_URL}/user/${userId}/active`, { active });
  }

  deleteUser(userId: number): Observable<void> {
    return this.http.delete<void>(`${API_URL}/user/${userId}`);
  }
}
