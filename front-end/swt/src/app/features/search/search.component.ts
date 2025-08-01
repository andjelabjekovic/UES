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

@Component({
  selector: 'app-search',
  templateUrl: './search.component.html',
  styleUrls: ['./search.component.css']
})
export class SearchComponent {

  searchedGroups: any[] = [];
  searchedPosts: any[] = [];

  searchQuery = '';
  searchedUsers: SearchedUser[] = [];

  constructor(private http: HttpClient, private toastr: ToastrService) { }

    search(): void {
      if (!this.searchQuery.trim()) return;

      let firstName = '';
      let lastName = '';
      const words = this.searchQuery.split(' ');

      if (words.length > 0) {
        firstName = words[0];
      }
      if (words.length > 1) {
        lastName = words[1];
      }

      let userParams = new HttpParams();
      if (firstName.trim() !== '') {
        userParams = userParams.set('firstName', firstName);
      }
      if (lastName.trim() !== '') {
        userParams = userParams.set('lastName', lastName);
      }

      // Pretraga korisnika
      this.http.get<any>(`${environment.apiURL}/user/search`, { params: userParams }).subscribe(resp => {
        this.searchedUsers = resp.data;
      });

      // Pretraga grupa
      const groupParams = new HttpParams().set('query', this.searchQuery);
      this.http.get<any>(`${environment.apiURL}/group/search`, { params: groupParams }).subscribe(resp => {
        this.searchedGroups = resp.data;
      });
          // 🔍 Pretraga postova (naslov, tekst, PDF)
    const postParams = new HttpParams().set('query', this.searchQuery);
    this.http.get<any>(`${environment.apiURL}/post/search`, { params: postParams }).subscribe(resp => {
      this.searchedPosts = resp.data;
    });
    }
    addFriend(userId: number) {
  this.http.post(`${environment.apiURL}/user/friend-requests/send`, { userId }).pipe(
    catchError(error => {
      this.toastr.error(error.error.message || 'Greška prilikom slanja zahteva');
      return throwError(() => error);
    })
  ).subscribe(() => {
    this.toastr.success('Friend request sent successfully');

    // Osvežavanje stanja korisnika (npr. postavi isFriend na true)
    const user = this.searchedUsers.find(u => u.id === userId);
    if (user) user.isFriend = true;
  });
}

   }
