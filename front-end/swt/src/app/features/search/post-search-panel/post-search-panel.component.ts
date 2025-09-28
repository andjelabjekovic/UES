import { HttpClient, HttpParams } from '@angular/common/http';
import { Component } from '@angular/core';
import { environment } from 'src/environments/environment';

interface SearchedPost {
  id: number;
  title: string;
  content: string;       // backend vraća kao content (DTO)
  totalLikes: number;    // zbog filtera po lajkovima
}

@Component({
  selector: 'app-post-search-panel',
  templateUrl: './post-search-panel.component.html',
  styleUrls: ['./post-search-panel.component.css']
})
export class PostSearchPanelComponent {

  // Polja za naprednu pretragu
  qTitle: string = '';           // naslov
  qText: string = '';            // tekst objave
  qPdf: string = '';             // tekst iz PDF-a
  minLikes?: number;
  maxLikes?: number;
  operator: 'AND' | 'OR' = 'OR';

  searchedPosts: SearchedPost[] = [];

  constructor(private http: HttpClient) {}

  search(): void {
    let params = new HttpParams();
    const add = (k: string, v: any) => {
      if (v !== undefined && v !== null && `${v}`.trim() !== '') {
        params = params.set(k, `${v}`);
      }
    };

    add('title', this.qTitle);
    add('text', this.qText);
    add('pdf', this.qPdf);
    add('minLikes', this.minLikes);
    add('maxLikes', this.maxLikes);
    add('operator', this.operator);

    this.http.get<SearchedPost[]>(`${environment.apiURL}/post/search`, { params })
      .subscribe(results => {
        this.searchedPosts = results;
      });
  }
}
