import { HttpClient, HttpParams } from '@angular/common/http';
import { Component } from '@angular/core';
import { environment } from 'src/environments/environment';

interface PostESDocument {
  id: number;
  title: string;
  text: string;
  pdfContent?: string;
}

@Component({
  selector: 'app-post-search-panel',
  templateUrl: './post-search-panel.component.html',
  styleUrls: ['./post-search-panel.component.css']
})
export class PostSearchPanelComponent {
  searchQuery = '';
  searchedPosts: PostESDocument[] = [];

  constructor(private http: HttpClient) {}

  search(): void {
    if (!this.searchQuery.trim()) return;

    const postParams = new HttpParams().set('query', this.searchQuery);
    this.http.get<PostESDocument[]>(`${environment.apiURL}/post/search`, { params: postParams })
      .subscribe(results => {
        this.searchedPosts = results;
      });
  }
}
