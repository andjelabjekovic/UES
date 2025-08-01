import { HttpClient } from "@angular/common/http";
import { Component } from "@angular/core";
import { MatDialogRef } from "@angular/material/dialog";
import { Router } from "@angular/router";
import { ToastrService } from "ngx-toastr";
import { environment } from "src/environments/environment";

@Component({
  templateUrl: './create-post-dialog.component.html',
  styleUrls: ['./create-post-dialog.component.css']
})
export class CreatePostDialogComponent {

  content: string = '';
  selectedPdf: File | null = null; // PDF dodato

  constructor(
    public dialogRef: MatDialogRef<CreatePostDialogComponent>, 
    private http: HttpClient, 
    private toastr: ToastrService,
    private router: Router
  ) {}

  // PDF dodato
  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files?.length) {
      this.selectedPdf = input.files[0];
    }
  }

  onSubmit(): void {
    if (this.content && this.selectedPdf) {
      const formData = new FormData();
      formData.append('content', this.content);
      formData.append('pdf', this.selectedPdf);

      this.http.post<any>(`${environment.apiURL}/post/create`, formData).subscribe({
        next: (data) => {
          this.toastr.success(data.message);
          this.dialogRef.close();
          this.router.navigate(['/home']);
        },
        error: (err) => {
          this.toastr.error('Greška prilikom kreiranja objave.');
          console.error(err);
        }
      });
    }
  }

  onCancel(): void {
    this.dialogRef.close();
  }
}
