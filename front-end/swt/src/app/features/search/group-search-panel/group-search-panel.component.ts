import { HttpClient, HttpParams } from '@angular/common/http';
import { Component } from '@angular/core';
import { ToastrService } from 'ngx-toastr';
import { catchError, throwError } from 'rxjs';
import { environment } from 'src/environments/environment';

interface SearchedUser {
  id: number;
  username: string;
  displayName?: string;
  firstName: string;
  lastName: string;
  isFriend: boolean;
}

interface SearchedGroup {
  id: number;
  name: string;
  description?: string;
  pdfContent?: string;
  postCount: number;
  avgLikes: number;
}


@Component({
  selector: 'app-group-search-panel',
  templateUrl: './group-search-panel.component.html',
  styleUrls: ['./group-search-panel.component.css']
})
export class GroupSearchPanelComponent {
  // POSTOJEĆE: za korisnike
  searchQuery = '';
  searchedUsers: SearchedUser[] = [];

  // POSTOJEĆE: za grupe (rezultati)
searchedGroups: SearchedGroup[] = [];


  // NOVO: polja za naprednu pretragu grupa
  qName: string = '';          // naziv
  qDescription: string = '';   // opis
  qPdf: string = '';           // tekst iz PDF-a
  operator: 'AND' | 'OR' = 'OR';
  minPosts?: number;
  maxPosts?: number;

  constructor(private http: HttpClient, private toastr: ToastrService) {}

  search(): void {
    // --- Users (OSTAJE KAO DO SADA: koristi searchQuery) ---
    if (this.searchQuery.trim()) {
      let firstName = '';
      let lastName = '';
      const words = this.searchQuery.split(' ');
      if (words.length > 0) firstName = words[0];
      if (words.length > 1) lastName = words[1];

      let userParams = new HttpParams();
      if (firstName.trim() !== '') userParams = userParams.set('firstName', firstName);
      if (lastName.trim() !== '') userParams = userParams.set('lastName', lastName);

      this.http.get<any>(`${environment.apiURL}/user/search`, { params: userParams })
        .subscribe(resp => {
          this.searchedUsers = resp.data;
        });
    } else {
      this.searchedUsers = [];
    }

    // --- Groups (NOVO: šaljemo qName/qDescription/qPdf + operator + min/max) ---
    let p = new HttpParams();
    const add = (k: string, v: any) => {
      if (v !== undefined && v !== null && `${v}`.trim() !== '') p = p.set(k, `${v}`);
    };

    add('qName', this.qName);
    add('qDescription', this.qDescription);
    add('qPdf', this.qPdf);
    add('operator', this.operator);
    add('minPosts', this.minPosts);
    add('maxPosts', this.maxPosts);

    // (Opcionalno) Ako želiš da "searchQuery" radi kao GLOBALNI brzi query za grupe:
    // add('query', this.searchQuery);

    this.http.get<any>(`${environment.apiURL}/group/search`, { params: p })
      .subscribe(resp => {
        this.searchedGroups = resp.data;
      });
  }

  addFriend(userId: number) {
    this.http.post(`${environment.apiURL}/user/friend-requests/send`, { userId }).pipe(
      catchError(error => {
        this.toastr.error(error?.error?.message || 'Greška prilikom slanja zahteva');
        return throwError(() => error);
      })
    ).subscribe(() => {
      this.toastr.success('Friend request sent successfully');
      const user = this.searchedUsers.find(u => u.id === userId);
      if (user) user.isFriend = true;
    });
  }
}
