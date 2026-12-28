import { fireEvent, render, screen } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { vi } from 'vitest';
import { DetailedResultsPage } from '@/pages/DetailedResultsPage';
import { api } from '@/lib/api';
import type { AnalysisDetailDto } from '@/types/api';

const sampleAnalysis: AnalysisDetailDto = {
  run: {
    id: 'run-1',
    assignmentId: 'assign-1',
    assignmentTitle: 'Distributed Systems Report',
    submissionDocumentId: 'doc-1',
    submissionFilename: 'My_Final_Report.docx',
    status: 'COMPLETED',
    engineVersion: 'deterministic-1.0',
    metCount: 1,
    partiallyMetCount: 0,
    notMetCount: 1,
    manualReviewCount: 0,
    unableToDetermineCount: 0,
    summaryText:
      'Your assignment has 1 met requirement(s), 0 partially met, 1 not met, 0 item(s) requiring manual review, and 0 unable to determine.',
    disclaimerText: 'SubmitCheck does not guarantee grades or plagiarism-free status.',
    startedAt: '2026-12-28T04:00:00Z',
    completedAt: '2026-12-28T04:00:02Z',
  },
  submissionDocument: {
    id: 'doc-1',
    assignmentId: 'assign-1',
    documentRole: 'SUBMISSION',
    originalFilename: 'My_Final_Report.docx',
    contentType: 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
    fileFormat: 'DOCX',
    fileSizeBytes: 12000,
    versionNumber: 1,
    parseStatus: 'PARSED',
    wordCount: 1650,
    pageCount: 5,
    figureCount: 1,
    tableCount: 1,
    referenceCount: 8,
    detectedCitationStyle: 'APA_7',
    createdAt: '2026-12-28T03:55:00Z',
  },
  submissionSections: [
    {
      id: 'sec-1',
      sectionOrder: 0,
      heading: '1. Introduction',
      headingLevel: 1,
      pageNumber: 1,
      paragraphStart: 0,
      paragraphEnd: 2,
      wordCount: 140,
      contentText: 'This paper evaluates consensus algorithms under network partitions.',
    },
    {
      id: 'sec-2',
      sectionOrder: 1,
      heading: '2. Methodology',
      headingLevel: 1,
      pageNumber: 2,
      paragraphStart: 3,
      paragraphEnd: 6,
      wordCount: 220,
      contentText: 'We benchmarked five nodes with simulated packet loss.',
    },
  ],
  findings: [
    {
      id: 'f-1',
      requirementItemId: 'req-1',
      requirementTitle: 'Required Section: Methodology',
      requirementCategory: 'REQUIRED_SECTION',
      status: 'MET',
      checkMethod: 'SECTION_DEPTH_CHECK',
      explanation: 'Found dedicated section 2. Methodology with 220 words.',
      evidenceExcerpt: 'We benchmarked five nodes with simulated packet loss.',
      evidencePage: 2,
      evidenceHeading: '2. Methodology',
      evidenceParagraphIndex: 3,
      recommendation: 'Verify rubric sub-criteria manually.',
      aiAssisted: false,
    },
    {
      id: 'f-2',
      requirementItemId: 'req-2',
      requirementTitle: 'Required Section: Conclusion',
      requirementCategory: 'REQUIRED_SECTION',
      status: 'NOT_MET',
      checkMethod: 'SECTION_HEADING_CHECK',
      explanation: 'No Conclusion section was found.',
      recommendation: 'Add a Conclusion summarizing key findings.',
      aiAssisted: false,
    },
  ],
};

describe('DetailedResultsPage Split View', () => {
  it('filters findings and highlights corresponding student document section', async () => {
    vi.spyOn(api, 'getAnalysis').mockResolvedValueOnce(sampleAnalysis);
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });

    render(
      <QueryClientProvider client={qc}>
        <MemoryRouter initialEntries={['/assignments/assign-1/results/run-1']}>
          <Routes>
            <Route
              path="/assignments/:id/results/:analysisId"
              element={<DetailedResultsPage />}
            />
          </Routes>
        </MemoryRouter>
      </QueryClientProvider>
    );

    expect(await screen.findByText('Distributed Systems Report')).toBeInTheDocument();
    expect(screen.getByText(/does not guarantee grades/i)).toBeInTheDocument();

    // First finding ('2. Methodology') is auto-selected and highlights the Methodology section
    const articles = screen.getAllByRole('article');
    expect(articles[1]).toHaveAttribute('data-highlighted', 'true');

    // Filter to Not met
    fireEvent.click(screen.getByRole('button', { name: /^Not met$/i }));
    expect(screen.getAllByText('Required Section: Conclusion').length).toBeGreaterThan(0);
    expect(screen.queryByText('Found dedicated section 2. Methodology with 220 words.')).not.toBeInTheDocument();
  });
});
