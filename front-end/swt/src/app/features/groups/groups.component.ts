import { HttpClient } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { ToastrService } from 'ngx-toastr';
import { catchError, throwError } from 'rxjs';
import { environment } from 'src/environments/environment';

interface Group {
  id: number;
  name: string;
  description: string;
  isMember: boolean;
  pdfUrl: string; //
}

@Component({
  selector: 'app-groups',
  templateUrl: './groups.component.html',
  styleUrls: ['./groups.component.css']
})
export class GroupsComponent implements OnInit {

  groups: Group[] = [];

  createGroupForm = new FormGroup({
    name: new FormControl<string | null>(null, [Validators.required]),
    description: new FormControl<string | null>(null, [Validators.required])
  });

  showCreateGroup: boolean = false;
  selectedPdf: File | null = null;

  constructor(private http: HttpClient, private toastr: ToastrService) { }

  ngOnInit() {
    this.getGroups();
  }
getGroups(): void {
  this.http.get<any>(`${environment.apiURL}/group`).subscribe(resp => {
    this.groups = (resp?.data ?? []).map((g: any) => ({
      id: g.id,
      name: g.name,
      description: g.description,
      isMember: g.isMember,
      // ⬇⬇⬇ NORMALIZACIJA NA JEDNO IME POLJA
      pdfUrl: g.pdfUrl ?? g.pdf_url ?? g.pdfURL ?? g.pdf ?? null
    }));
  });
}


  toggleCreateGroup(): void {
    this.showCreateGroup = !this.showCreateGroup;
    if (!this.showCreateGroup) {
      this.createGroupForm.reset();
      this.selectedPdf = null;
    }
  }

  onPdfSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files?.length) {
      this.selectedPdf = input.files[0];
    } else {
      this.selectedPdf = null;
    }
  }

  createGroup(): void {
    if (this.createGroupForm.valid && this.selectedPdf) {
      const { name, description } = this.createGroupForm.value;

      const formData = new FormData();
      formData.append('name', (name ?? '').toString());
      formData.append('description', (description ?? '').toString());
      formData.append('pdf', this.selectedPdf, this.selectedPdf.name);

      this.http.post<any>(`${environment.apiURL}/group/create`, formData).pipe(
        catchError(error => {
          this.toastr.error(error?.error?.message || 'Greška prilikom kreiranja grupe.');
          return throwError(() => error);
        })
      ).subscribe(() => {
        this.toastr.success('Group created successfully');
        this.getGroups();
        this.createGroupForm.reset();
        this.selectedPdf = null;
        this.showCreateGroup = false;
      });
    }
  }

  onJoin(groupId: number) {
    this.http.post(`${environment.apiURL}/group/${groupId}/create-request`, {}).pipe(
      catchError(error => {
        this.toastr.error(error?.error?.message || 'Greška prilikom slanja zahteva.');
        return throwError(() => error);
      })
    ).subscribe(() => {
      this.toastr.success('Request sent successfully');
    });
  }
  // ...tvoj postojeći kod
//
 getFullPdfUrl(pdfUrl: string): string {
  const minioBaseUrl = "http://localhost:9000"; // ili druga adresa ako koristiš reverse proxy
  const bucket = "ues-bucket";
  return `${minioBaseUrl}/${bucket}${pdfUrl}`;
}

extractPdfName(url: string): string {
  const filename = url.split('/').pop() || '';
  const parts = filename.split('_');
  return parts.length > 1 ? parts.slice(1).join('_') : filename;
}

}
