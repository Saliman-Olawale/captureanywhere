import { Component, inject } from '@angular/core';
import { Brand } from 'shared';
import { Network } from '../network';

@Component({
  selector: 'scan-home',
  imports: [Brand],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  protected readonly online = inject(Network).online;
}
