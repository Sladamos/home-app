import { TestBed } from '@angular/core/testing';
import shared from './task-sentences.json';
import { TaskSentence, TaskSentenceService } from './task-sentence.service';

describe('TaskSentenceService and the phone', () => {
  it.each(shared.cases.map((example) => [example.text, example] as const))(
    'reads "%s" the same way as the phone',
    (_, { text, now, sentence }) => {
      const taskSentenceService = TestBed.inject(TaskSentenceService);

      expect(taskSentenceService.read(text, now)).toEqual(sentence as TaskSentence);
    },
  );
});
