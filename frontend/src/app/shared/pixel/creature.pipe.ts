import { Pipe, PipeTransform } from '@angular/core';
import { creature } from './creature';

/** The monster of a user, for the rows of a sprite. */
@Pipe({ name: 'creature' })
export class CreaturePipe implements PipeTransform {
  transform(id: string): string[] {
    return creature(id);
  }
}
