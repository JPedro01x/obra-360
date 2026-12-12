import type { ProjectDocument } from '../../types';

export type NewProjectDocument = Omit<ProjectDocument, 'id' | 'updatedAt'>;

export interface DocumentManagerPort {
  getByProjectId(projectId: string): Promise<ProjectDocument[]>;
  upload(document: NewProjectDocument): Promise<ProjectDocument>;
  approve(documentId: string): Promise<boolean>;
}
